package com.hospital.datamining.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.datamining.algorithm.*;
import com.hospital.datamining.algorithm.apriori.AprioriAlgorithm;
import com.hospital.datamining.algorithm.fpgrowth.FPGrowthAlgorithm;
import com.hospital.dto.MiningRequestDto;
import com.hospital.entity.*;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.hospital.service.AuditLogService;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class MiningService {

    private final Map<String, AssociationMiningAlgorithm> algorithms;
    private final DatasetRepository datasetRepository;
    private final DatasetVersionRepository datasetVersionRepository;
    private final PreprocessingRunRepository preprocessingRunRepository;
    private final SplitManifestRepository splitManifestRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final VersionedDrugMappingRepository versionedDrugMappingRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final MiningRunRepository miningRunRepository;
    private final FrequentItemsetRepository frequentItemsetRepository;
    private final AssociationRuleRepository associationRuleRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Set<Long> activeRunIds = ConcurrentHashMap.newKeySet();

    @Value("${app.storage.experiments-dir:experiments}")
    private String experimentsDir;

    @Value("${app.mining.default-seed:42}")
    private long defaultSeed;

    public MiningService(
            DatasetRepository datasetRepository,
            DatasetVersionRepository datasetVersionRepository,
            PreprocessingRunRepository preprocessingRunRepository,
            SplitManifestRepository splitManifestRepository,
            DrugMappingRepository drugMappingRepository,
            VersionedDrugMappingRepository versionedDrugMappingRepository,
            MiningTransactionRepository miningTransactionRepository,
            MiningRunRepository miningRunRepository,
            FrequentItemsetRepository frequentItemsetRepository,
            AssociationRuleRepository associationRuleRepository,
            AuditLogService auditLogService) {
        this.datasetRepository = datasetRepository;
        this.datasetVersionRepository = datasetVersionRepository;
        this.preprocessingRunRepository = preprocessingRunRepository;
        this.splitManifestRepository = splitManifestRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.versionedDrugMappingRepository = versionedDrugMappingRepository;
        this.miningTransactionRepository = miningTransactionRepository;
        this.miningRunRepository = miningRunRepository;
        this.frequentItemsetRepository = frequentItemsetRepository;
        this.associationRuleRepository = associationRuleRepository;
        this.auditLogService = auditLogService;

        Map<String, AssociationMiningAlgorithm> map = new LinkedHashMap<>();
        AprioriAlgorithm apriori = new AprioriAlgorithm();
        FPGrowthAlgorithm fpGrowth = new FPGrowthAlgorithm();
        map.put(apriori.getAlgorithmName(), apriori);
        map.put(fpGrowth.getAlgorithmName(), fpGrowth);
        this.algorithms = Collections.unmodifiableMap(map);
    }

    public MiningRun createPendingRun(String algorithmName, MiningRequestDto req, String username) {
        Dataset dataset = datasetRepository.findById(req.getDatasetId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dataset ID=" + req.getDatasetId()));
        String algoKey = normalizeAlgorithmName(algorithmName);
        if (!algorithms.containsKey(algoKey)) {
            throw new BusinessValidationException("Thuật toán không hợp lệ: " + algorithmName);
        }
        if (req.getMinSupport() < 0.001 || req.getMinSupport() > 1.0) {
            throw new BusinessValidationException("Min Support phải nằm trong đoạn [0.001, 1.0].");
        }
        if (req.getMinConfidence() < 0.01 || req.getMinConfidence() > 1.0) {
            throw new BusinessValidationException("Min Confidence phải nằm trong đoạn [0.01, 1.0].");
        }
        if (req.getMaxItemsetSize() < 2 || req.getMaxItemsetSize() > 5) {
            throw new BusinessValidationException("Max Itemset Size phải nằm trong đoạn [2, 5].");
        }

        String method = "TEMPORAL".equalsIgnoreCase(req.getTransactionMethod()) ? "TEMPORAL" : "ADMISSION";
        String splitScope = normalizeSplitScope(req.getSplitScope());

        Long prId = req.getPreprocessingRunId();
        if (prId == null) {
            prId = preprocessingRunRepository.findTopByDatasetIdOrderByCreatedAtDesc(dataset.getId())
                    .map(PreprocessingRun::getId).orElse(null);
        }
        Long splitManifestId = prId != null
                ? splitManifestRepository.findByPreprocessingRunId(prId).map(SplitManifest::getId).orElse(null)
                : splitManifestRepository.findTopByDatasetIdOrderByCreatedAtDesc(dataset.getId()).map(SplitManifest::getId).orElse(null);
        Optional<DatasetVersion> dv = datasetVersionRepository.findTopByDatasetIdOrderByCreatedAtDesc(dataset.getId());

        MiningRun run = new MiningRun();
        run.setRunCode(algoKey.substring(0, 3) + "-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
        run.setDatasetId(dataset.getId());
        run.setPreprocessingRunId(prId);
        run.setSplitManifestId(splitManifestId);
        run.setDatasetVersionId(dv.map(DatasetVersion::getId).orElse(null));
        run.setDatasetChecksum(dv.map(DatasetVersion::getSha256Checksum).orElse(null));
        run.setRandomSeed(defaultSeed);
        run.setAlgorithmName(algoKey);
        run.setTransactionMethod(method);
        run.setSplitScope(splitScope);
        run.setMinSupport(req.getMinSupport());
        run.setMinConfidence(req.getMinConfidence());
        run.setMinLift(req.getMinLift());
        run.setMinSupportCount(req.getMinSupportCount());
        run.setMaxItemsetSize(req.getMaxItemsetSize());
        run.setStatus("PENDING");
        run.setCreatedBy(username);
        try {
            Map<String, Object> snapshot = new LinkedHashMap<>();
            snapshot.put("algorithm", algoKey);
            snapshot.put("method", method);
            snapshot.put("splitScope", splitScope);
            snapshot.put("minSupport", req.getMinSupport());
            snapshot.put("minConfidence", req.getMinConfidence());
            snapshot.put("minLift", req.getMinLift());
            snapshot.put("minSupportCount", req.getMinSupportCount());
            snapshot.put("maxItemsetSize", req.getMaxItemsetSize());
            snapshot.put("preprocessingRunId", prId);
            snapshot.put("splitManifestId", splitManifestId);
            snapshot.put("seed", defaultSeed);
            run.setConfigSnapshotJson(objectMapper.writeValueAsString(snapshot));
        } catch (Exception ignored) {
        }
        return miningRunRepository.save(run);
    }

    @Async("miningExecutor")
    public void executeMiningJobAsync(Long runId) {
        executeMiningRun(runId);
    }

    @Transactional
    public MiningRun executeMiningRun(Long runId) {
        if (!activeRunIds.add(runId)) {
            throw new BusinessValidationException("Tác vụ khai phá #" + runId + " đang được thực thi.");
        }
        MiningRun run = miningRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mining run ID=" + runId));
        try {
            if ("COMPLETED".equals(run.getStatus())) {
                return run;
            }
            run.setStatus("RUNNING");
            run.setStartedAt(LocalDateTime.now());
            run = miningRunRepository.save(run);

            List<MiningTransaction> dbTransactions = loadTransactionsForScope(
                    run.getDatasetId(), run.getPreprocessingRunId(), run.getTransactionMethod(), run.getSplitScope());
            if (dbTransactions.isEmpty()) {
                throw new BusinessValidationException("Không có tập giao dịch cho phương pháp "
                        + run.getTransactionMethod() + " / " + run.getSplitScope() + ". Vui lòng chạy tiền xử lý trước.");
            }

            List<Transaction> domainTxs = dbTransactions.stream()
                    .map(t -> new Transaction(
                            t.getTransactionCode(),
                            t.getSubjectId(),
                            t.getHadmId(),
                            t.getSplitSet(),
                            t.getItems().stream().map(MiningTransactionItem::getDrugCode).collect(Collectors.toSet())))
                    .toList();

            MiningConfig config = new MiningConfig(
                    run.getMinSupport(),
                    run.getMinConfidence(),
                    run.getMinLift(),
                    run.getMinSupportCount(),
                    run.getMaxItemsetSize()
            );
            config.setTransactionMethod(run.getTransactionMethod());

            AssociationMiningAlgorithm algo = algorithms.get(run.getAlgorithmName());
            MiningResult result = algo.mine(domainTxs, config);

            Map<String, String> codeToName = resolveCodeToNameMap(run.getDatasetId(), run.getPreprocessingRunId());

            persistFrequentItemsets(run.getId(), result.getFrequentItemsets(), codeToName);
            persistRules(run.getId(), result.getRules(), codeToName);
            exportRunResultsCsv(run, result, codeToName);

            run.setTotalTransactions(result.getTotalTransactions());
            run.setFrequentItemsetCount((long) result.getFrequentItemsets().size());
            run.setRuleCount((long) result.getRules().size());
            run.setItemsetMiningMs(result.getItemsetMiningMs());
            run.setRuleGenMs(result.getRuleGenMs());
            run.setExecutionTimeMs(result.getExecutionTimeMs());
            run.setMemoryUsedBytes(result.getMemoryUsedBytes());
            run.setStatus("COMPLETED");
            run.setCompletedAt(LocalDateTime.now());
            run = miningRunRepository.save(run);

            auditLogService.log(run.getCreatedBy(), "RUN_MINING_" + run.getAlgorithmName(), "MiningRun#" + run.getId(),
                    "Tx=" + run.getTotalTransactions() + ", Scope=" + run.getSplitScope()
                            + ", Itemsets=" + run.getFrequentItemsetCount() + ", Rules=" + run.getRuleCount());
            return run;
        } catch (Exception ex) {
            run.setStatus("FAILED");
            run.setErrorMessage(ex.getMessage());
            run.setCompletedAt(LocalDateTime.now());
            return miningRunRepository.save(run);
        } finally {
            activeRunIds.remove(runId);
        }
    }

    public List<MiningTransaction> loadTransactionsForScope(Long datasetId, Long preprocessingRunId, String method, String splitScope) {
        List<MiningTransaction> txs;
        if (preprocessingRunId != null) {
            if ("ALL".equalsIgnoreCase(splitScope)) {
                txs = miningTransactionRepository.findWithItemsByPreprocessingRunAndMethod(preprocessingRunId, method);
            } else {
                txs = miningTransactionRepository.findWithItemsByPreprocessingRunAndMethodAndSplit(preprocessingRunId, method, splitScope);
            }
            if (!txs.isEmpty()) {
                return txs;
            }
        }
        if ("ALL".equalsIgnoreCase(splitScope)) {
            return miningTransactionRepository.findWithItemsByDatasetAndMethod(datasetId, method);
        }
        return miningTransactionRepository.findWithItemsByDatasetAndMethodAndSplit(datasetId, method, splitScope);
    }

    public Map<String, String> resolveCodeToNameMap(Long datasetId, Long preprocessingRunId) {
        if (preprocessingRunId != null) {
            List<VersionedDrugMapping> vList = versionedDrugMappingRepository.findByPreprocessingRunIdOrderByOccurrenceCountDesc(preprocessingRunId);
            if (!vList.isEmpty()) {
                return vList.stream().collect(Collectors.toMap(
                        VersionedDrugMapping::getDrugCode, VersionedDrugMapping::getCanonicalName, (a, b) -> a));
            }
        }
        return drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(datasetId)
                .stream()
                .collect(Collectors.toMap(DrugMapping::getDrugCode, DrugMapping::getCanonicalName, (a, b) -> a));
    }

    private void persistFrequentItemsets(Long runId, List<Itemset> itemsets, Map<String, String> codeToName) {
        List<FrequentItemset> entities = new ArrayList<>(itemsets.size());
        for (Itemset is : itemsets) {
            FrequentItemset fi = new FrequentItemset();
            fi.setMiningRunId(runId);
            fi.setItemsetKey(truncate(is.getKey(), 191));
            fi.setItemsetSize(is.size());
            fi.setSupportCount(is.getSupportCount());
            fi.setSupport(is.getSupport());
            for (String code : is.getItems()) {
                FrequentItemsetItem item = new FrequentItemsetItem();
                item.setFrequentItemset(fi);
                item.setDrugCode(code);
                item.setDrugName(truncate(codeToName.getOrDefault(code, code), 191));
                fi.getItems().add(item);
            }
            entities.add(fi);
        }
        int batch = 300;
        for (int i = 0; i < entities.size(); i += batch) {
            frequentItemsetRepository.saveAll(entities.subList(i, Math.min(i + batch, entities.size())));
        }
    }

    private void persistRules(Long runId, List<AssociationRule> rules, Map<String, String> codeToName) {
        List<AssociationRuleEntity> entities = new ArrayList<>(rules.size());
        for (AssociationRule r : rules) {
            AssociationRuleEntity entity = new AssociationRuleEntity();
            entity.setMiningRunId(runId);
            entity.setAntecedentKey(truncate(r.getAntecedentKey(), 191));
            entity.setConsequentKey(truncate(r.getConsequentKey(), 191));
            entity.setAntecedentNames(truncate(joinNames(r.getAntecedent(), codeToName), 500));
            entity.setConsequentNames(truncate(joinNames(r.getConsequent(), codeToName), 500));
            entity.setAntecedentSize(r.getAntecedent().size());
            entity.setConsequentSize(r.getConsequent().size());
            entity.setSupportCount(r.getSupportCount());
            entity.setSupport(r.getSupport());
            entity.setConfidence(r.getConfidence());
            entity.setLift(r.getLift());
            entity.setLeverage(r.getLeverage());
            entity.setConviction(RuleMetricsCalculator.toDbFiniteConviction(r.getConviction()));
            entity.setEvidenceStatus("PENDING_EVALUATION");
            entity.setValidationEvidenceStatus("PENDING_EVALUATION");
            entity.setTestEvidenceStatus("PENDING_EVALUATION");

            for (String code : r.getAntecedent()) {
                AssociationRuleItem item = new AssociationRuleItem();
                item.setRule(entity);
                item.setRoleType("ANTECEDENT");
                item.setDrugCode(code);
                item.setDrugName(truncate(codeToName.getOrDefault(code, code), 191));
                entity.getItems().add(item);
            }
            for (String code : r.getConsequent()) {
                AssociationRuleItem item = new AssociationRuleItem();
                item.setRule(entity);
                item.setRoleType("CONSEQUENT");
                item.setDrugCode(code);
                item.setDrugName(truncate(codeToName.getOrDefault(code, code), 191));
                entity.getItems().add(item);
            }
            entities.add(entity);
        }
        int batch = 300;
        for (int i = 0; i < entities.size(); i += batch) {
            associationRuleRepository.saveAll(entities.subList(i, Math.min(i + batch, entities.size())));
        }
    }

    private void exportRunResultsCsv(MiningRun run, MiningResult result, Map<String, String> codeToName) {
        try {
            Path resultsDir = Paths.get(experimentsDir, "results");
            Files.createDirectories(resultsDir);
            Path csvPath = resultsDir.resolve("rules_" + run.getRunCode() + ".csv");
            try (BufferedWriter w = Files.newBufferedWriter(csvPath, StandardCharsets.UTF_8);
                 CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder()
                         .setHeader("antecedent_codes", "consequent_codes", "antecedent_names", "consequent_names",
                                 "support_count", "support", "confidence", "lift", "leverage", "conviction").build())) {
                for (AssociationRule r : result.getRules()) {
                    p.printRecord(
                            r.getAntecedentKey(),
                            r.getConsequentKey(),
                            joinNames(r.getAntecedent(), codeToName),
                            joinNames(r.getConsequent(), codeToName),
                            r.getSupportCount(),
                            r.getSupport(),
                            r.getConfidence(),
                            r.getLift(),
                            r.getLeverage(),
                            RuleMetricsCalculator.toDbFiniteConviction(r.getConviction())
                    );
                }
            }
        } catch (Exception ignored) {
        }
    }

    private String joinNames(Collection<String> codes, Map<String, String> codeToName) {
        return codes.stream().map(c -> codeToName.getOrDefault(c, c)).collect(Collectors.joining(" + "));
    }

    private String normalizeAlgorithmName(String name) {
        if (name == null) return "";
        String upper = name.trim().toUpperCase(Locale.ROOT).replace("-", "_");
        if ("FPGROWTH".equals(upper)) return "FP_GROWTH";
        return upper;
    }

    private String normalizeSplitScope(String scope) {
        if (scope == null || scope.isBlank()) return "TRAIN";
        String upper = scope.trim().toUpperCase(Locale.ROOT);
        if (Set.of("TRAIN", "VALIDATION", "TEST", "ALL").contains(upper)) {
            return upper;
        }
        return "TRAIN";
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
