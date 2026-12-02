package com.hospital.datamining.evaluation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.hospital.datamining.algorithm.*;
import com.hospital.datamining.algorithm.apriori.AprioriAlgorithm;
import com.hospital.datamining.algorithm.fpgrowth.FPGrowthAlgorithm;
import com.hospital.datamining.analysis.DataAnalysisService;
import com.hospital.datamining.model.MiningService;
import com.hospital.datamining.model.ModelVersionService;
import com.hospital.datamining.preprocessing.DataPreprocessingService;
import com.hospital.dto.EdaReportDto;
import com.hospital.dto.MiningRequestDto;
import com.hospital.entity.*;
import com.hospital.repository.*;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Runner thực nghiệm khoa học trên dữ liệu thật MIMIC-III Clinical Database Demo v1.4.
 * Đọc cấu hình từ experiments/configs/experiment_grid.json, chạy đa vòng lặp có warm-up JVM,
 * kiểm chứng tương đương Apriori=FP-Growth, so sánh ADMISSION vs TEMPORAL, ablation BASE fluids,
 * 6 chiến lược xếp hạng, 5 baselines, multi-hide-ratio, 5-fold Group CV, Bootstrap 95% CI, Scalability.
 */
@Component
@Profile("experiment")
public class RealExperimentRunner implements CommandLineRunner {

    private static final int WARMUP_ITERS = 2;
    private static final int BENCH_ITERS = 5;

    private final DatasetRepository datasetRepository;
    private final PreprocessingRunRepository preprocessingRunRepository;
    private final DataPreprocessingService preprocessingService;
    private final DataAnalysisService analysisService;
    private final MiningService miningService;
    private final ModelEvaluationService evaluationService;
    private final ModelSelectionService modelSelectionService;
    private final ModelVersionService modelVersionService;
    private final ModelVersionRepository modelVersionRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final AssociationRuleRepository associationRuleRepository;
    private final ExperimentRunRepository experimentRunRepository;
    private final ConfigurableApplicationContext applicationContext;

    public RealExperimentRunner(
            DatasetRepository datasetRepository,
            PreprocessingRunRepository preprocessingRunRepository,
            DataPreprocessingService preprocessingService,
            DataAnalysisService analysisService,
            MiningService miningService,
            ModelEvaluationService evaluationService,
            ModelSelectionService modelSelectionService,
            ModelVersionService modelVersionService,
            ModelVersionRepository modelVersionRepository,
            EvaluationResultRepository evaluationResultRepository,
            AssociationRuleRepository associationRuleRepository,
            ExperimentRunRepository experimentRunRepository,
            ConfigurableApplicationContext applicationContext) {
        this.datasetRepository = datasetRepository;
        this.preprocessingRunRepository = preprocessingRunRepository;
        this.preprocessingService = preprocessingService;
        this.analysisService = analysisService;
        this.miningService = miningService;
        this.evaluationService = evaluationService;
        this.modelSelectionService = modelSelectionService;
        this.modelVersionService = modelVersionService;
        this.modelVersionRepository = modelVersionRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.associationRuleRepository = associationRuleRepository;
        this.experimentRunRepository = experimentRunRepository;
        this.applicationContext = applicationContext;
    }

    @Override
    public void run(String... args) throws Exception {
        ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        Path rawCsv = Paths.get("datasets/raw/PRESCRIPTIONS.csv");
        if (!Files.exists(rawCsv)) {
            System.err.println("Missing dataset file: " + rawCsv.toAbsolutePath());
            return;
        }

        String expCode = "EXP-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path runDir = Paths.get("experiments", "runs", expCode);
        Path resultsDir = Paths.get("experiments", "results");
        Files.createDirectories(runDir);
        Files.createDirectories(resultsDir);

        // 1. Đọc experiment_grid.json
        Path configPath = Paths.get("experiments/configs/experiment_grid.json");
        Map<String, Object> gridConfig = mapper.readValue(configPath.toFile(), new TypeReference<>() {});
        mapper.writeValue(runDir.resolve("config_snapshot.json").toFile(), gridConfig);

        long seed = ((Number) gridConfig.getOrDefault("seed", 42)).longValue();
        @SuppressWarnings("unchecked")
        Map<String, Object> paramGrid = (Map<String, Object>) gridConfig.get("parameter_grid");
        List<Double> minSupports = toDoubleList(paramGrid.get("min_support"));
        List<Double> minConfidences = toDoubleList(paramGrid.get("min_confidence"));
        List<Double> minLifts = toDoubleList(paramGrid.get("min_lift"));
        int minSupportCount = ((Number) paramGrid.getOrDefault("min_support_count", 3)).intValue();
        int maxItemsetSize = ((Number) paramGrid.getOrDefault("max_itemset_size", 3)).intValue();
        @SuppressWarnings("unchecked")
        List<String> txMethods = (List<String>) gridConfig.getOrDefault("transaction_methods", List.of("ADMISSION", "TEMPORAL"));

        // 2. Nhập dataset MIMIC-III Demo nếu chưa có
        Dataset dataset = datasetRepository.findAllByOrderByUploadedAtDesc().stream()
                .filter(d -> d.getFileName().contains("PRESCRIPTIONS.csv"))
                .findFirst()
                .orElse(null);
        if (dataset == null) {
            dataset = preprocessingService.importFromCsvFile(
                    rawCsv,
                    "MIMIC-III Clinical Database Demo v1.4",
                    "PhysioNet (Johnson et al., 2016)",
                    "v1.4-demo",
                    "Dữ liệu kê đơn bệnh nhân ICU từ PhysioNet MIMIC-III Demo v1.4",
                    "admin"
            );
        }

        // 3. Ablation excludeBaseFluids=false vs true (trước khi chốt bản chính thức excludeBaseFluids=true)
        DataQualityReport withBaseReport = preprocessingService.runVersionedPreprocessing(
                dataset.getId(), "ADMISSION", false, 1, 30, seed, "admin");
        DataQualityReport mainReport = preprocessingService.runVersionedPreprocessing(
                dataset.getId(), "BOTH", true, 1, 30, seed, "admin");
        Long mainPrId = mainReport.getPreprocessingRunId();
        PreprocessingRun mainPr = preprocessingRunRepository.findById(mainPrId).orElseThrow();

        // Lưu EDA chuyên sâu
        EdaReportDto edaAdmission = analysisService.analyzeDataset(dataset.getId(), "ADMISSION");
        mapper.writeValue(resultsDir.resolve("eda_summary.json").toFile(), edaAdmission);
        mapper.writeValue(runDir.resolve("eda_summary.json").toFile(), edaAdmission);

        // Ghi nhận ablation BASE fluids
        Map<String, Object> baseAblation = compareBaseFluidsAblation(
                dataset.getId(), withBaseReport.getPreprocessingRunId(), mainPrId, minSupportCount, maxItemsetSize);
        mapper.writeValue(runDir.resolve("exclude_base_ablation.json").toFile(), baseAblation);

        ExperimentRun expEntity = new ExperimentRun();
        expEntity.setExperimentCode(expCode);
        expEntity.setDatasetId(dataset.getId());
        expEntity.setPreprocessingRunId(mainPrId);
        expEntity.setConfigJson(mapper.writeValueAsString(gridConfig));
        expEntity.setStatus("RUNNING");
        expEntity.setCreatedBy("admin");
        expEntity = experimentRunRepository.save(expEntity);

        AprioriAlgorithm apriori = new AprioriAlgorithm();
        FPGrowthAlgorithm fpGrowth = new FPGrowthAlgorithm();

        // 4. Warm-up JVM trên dữ liệu thật
        List<MiningTransaction> warmupDbTxs = miningService.loadTransactionsForScope(dataset.getId(), mainPrId, "ADMISSION", "TRAIN");
        List<Transaction> warmupDomain = toDomainTransactions(warmupDbTxs);
        MiningConfig warmupCfg = new MiningConfig(0.15, 0.50, 1.2, minSupportCount, maxItemsetSize);
        for (int w = 0; w < WARMUP_ITERS; w++) {
            apriori.mine(warmupDomain, warmupCfg);
            fpGrowth.mine(warmupDomain, warmupCfg);
        }

        // 5. Full Grid Benchmark + Persistence của nhóm tham số chuẩn + Kiểm chứng tương đương RQ1
        List<Map<String, Object>> fullGridRows = new ArrayList<>();
        List<MiningRun> dbPersistedCandidates = new ArrayList<>();
        long equivalenceViolations = 0;

        AssociationRuleGenerator ruleGenerator = new AssociationRuleGenerator();
        for (String method : txMethods) {
            List<MiningTransaction> trainDb = miningService.loadTransactionsForScope(dataset.getId(), mainPrId, method, "TRAIN");
            List<MiningTransaction> valDb = miningService.loadTransactionsForScope(dataset.getId(), mainPrId, method, "VALIDATION");
            List<Transaction> trainDomain = toDomainTransactions(trainDb);
            List<Set<String>> valSets = toCodeSets(valDb);
            ModelEvaluationService.BaselineModels trainBaselines = evaluationService.buildBaselineModels(trainDb);

            for (double sup : minSupports) {
                // Khai phá & đo benchmark tập phổ biến 5 vòng lặp cho mỗi (method, minSupport) — tránh lặp lại 16 lần vô ích
                MiningConfig baseCfg = new MiningConfig(sup, 0.50, 1.2, minSupportCount, maxItemsetSize);
                baseCfg.setTransactionMethod(method);
                BenchmarkResult apBaseBench = benchmarkAlgorithm(apriori, trainDomain, baseCfg, BENCH_ITERS);
                BenchmarkResult fpBaseBench = benchmarkAlgorithm(fpGrowth, trainDomain, baseCfg, BENCH_ITERS);

                Map<String, Long> apItemsetMap = apBaseBench.sampleResult.getFrequentItemsets().stream()
                        .collect(Collectors.toMap(Itemset::getKey, Itemset::getSupportCount));
                Map<String, Long> fpItemsetMap = fpBaseBench.sampleResult.getFrequentItemsets().stream()
                        .collect(Collectors.toMap(Itemset::getKey, Itemset::getSupportCount));
                boolean itemsetsEqual = apItemsetMap.equals(fpItemsetMap);

                for (double conf : minConfidences) {
                    for (double lift : minLifts) {
                        MiningConfig cfg = new MiningConfig(sup, conf, lift, minSupportCount, maxItemsetSize);
                        cfg.setTransactionMethod(method);

                        long tRuleAp0 = System.nanoTime();
                        List<AssociationRule> apRules = ruleGenerator.generateRules(
                                apBaseBench.sampleResult.getFrequentItemsets(), trainDomain.size(), cfg);
                        double apRuleMs = (System.nanoTime() - tRuleAp0) / 1_000_000.0;

                        long tRuleFp0 = System.nanoTime();
                        List<AssociationRule> fpRules = ruleGenerator.generateRules(
                                fpBaseBench.sampleResult.getFrequentItemsets(), trainDomain.size(), cfg);
                        double fpRuleMs = (System.nanoTime() - tRuleFp0) / 1_000_000.0;

                        boolean equivOk = itemsetsEqual && apRules.size() == fpRules.size();
                        if (!equivOk) equivalenceViolations++;

                        // Đánh giá trên Validation cho cấu hình này
                        List<AssociationRuleEntity> inMemRules = toTransientRuleEntities(fpRules);
                        ModelEvaluationService.RetentionSummary ret = evaluationService.evaluateRuleRetention(
                                inMemRules, valSets, "VALIDATION", conf, minSupportCount);
                        ModelEvaluationService.EvalSummary eval5 = evaluationService.runMaskedItemEvaluation(
                                valSets, inMemRules, trainBaselines, 5,
                                ModelEvaluationService.RankingStrategy.LIFT_X_CONF, 0.30, false, false);

                        List<Object[]> algoRows = List.of(
                                new Object[]{apBaseBench, apRules.size(), apRuleMs},
                                new Object[]{fpBaseBench, fpRules.size(), fpRuleMs}
                        );
                        for (Object[] tuple : algoRows) {
                            BenchmarkResult b = (BenchmarkResult) tuple[0];
                            int ruleCnt = (Integer) tuple[1];
                            double rMs = (Double) tuple[2];
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("algorithm", b.algorithmName);
                            row.put("method", method);
                            row.put("minSupport", sup);
                            row.put("minConfidence", conf);
                            row.put("minLift", lift);
                            row.put("totalTransactions", b.sampleResult.getTotalTransactions());
                            row.put("frequentItemsets", b.sampleResult.getFrequentItemsets().size());
                            row.put("rules", ruleCnt);
                            row.put("medianTimeMs", round3(b.medianItemsetMs + rMs));
                            row.put("iqrTimeMs", round3(b.iqrMs));
                            row.put("minTimeMs", round3(b.minMs));
                            row.put("maxTimeMs", round3(b.maxMs));
                            row.put("memoryBytes", b.medianMemBytes);
                            row.put("equivVerified", equivOk);
                            row.put("valPrecisionAt5", round4(eval5.precision));
                            row.put("valRecallAt5", round4(eval5.recall));
                            row.put("valHitRateAt5", round4(eval5.hitRate));
                            row.put("valF1At5", round4(eval5.f1));
                            row.put("valMacroF1At5", round4(eval5.macroF1));
                            row.put("valMicroF1At5", round4(eval5.microF1));
                            row.put("valMrr", round4(eval5.mrr));
                            row.put("valNdcgAt5", round4(eval5.ndcg));
                            row.put("valQueryCoverage", round4(eval5.queryCoverage));
                            row.put("valItemCoverage", round4(eval5.itemCoverage));
                            row.put("valStrictRetention", round4(ret.strictRetentionRate));
                            row.put("valRelaxedRetention", round4(ret.relaxedRetentionRate));
                            row.put("valMedianLift", round4(ret.medianLift));
                            row.put("basePopPrecAt5", round4(eval5.baselinePopPrecision));
                            row.put("baseCoocPrecAt5", round4(eval5.baselineCoocPrecision));
                            row.put("baseJaccardPrecAt5", round4(eval5.baselineJaccardPrecision));
                            row.put("baseCondProbPrecAt5", round4(eval5.baselineCondProbPrecision));
                            row.put("baseCosinePrecAt5", round4(eval5.baselineCosinePrecision));
                            fullGridRows.add(row);
                        }

                        // Persist các cấu hình đại diện vào CSDL (lift = 1.2, conf in {0.50, 0.70}, và quy mô luật <= 8000 để nhanh gọn)
                        if (Math.abs(lift - 1.2) < 1e-6 && (conf == 0.50 || conf == 0.70)
                                && !fpRules.isEmpty() && fpRules.size() <= 8000) {
                            for (String algoName : List.of("APRIORI", "FP_GROWTH")) {
                                MiningRequestDto req = new MiningRequestDto();
                                req.setDatasetId(dataset.getId());
                                req.setPreprocessingRunId(mainPrId);
                                req.setTransactionMethod(method);
                                req.setSplitScope("TRAIN");
                                req.setMinSupport(sup);
                                req.setMinConfidence(conf);
                                req.setMinLift(lift);
                                req.setMinSupportCount(minSupportCount);
                                req.setMaxItemsetSize(maxItemsetSize);
                                MiningRun savedRun = miningService.executeMiningRun(miningService.createPendingRun(algoName, req, "admin").getId());
                                evaluationService.evaluateRun(savedRun.getId(), "VALIDATION", "admin");
                                dbPersistedCandidates.add(savedRun);
                            }
                        }
                    }
                }
            }
        }

        // 6. Chọn mô hình tốt nhất khách quan trên tập VALIDATION (ModelSelectionService)
        ModelSelectionService.CandidateScore winner = modelSelectionService.selectBestModelOnValidation(dbPersistedCandidates, 10L);
        MiningRun bestRun = winner != null ? winner.run() : null;

        if (bestRun != null) {
            // Đánh giá cuối cùng trên tập TEST
            evaluationService.evaluateRun(bestRun.getId(), "TEST", "admin");

            // Ranking Strategy Ablation & Single-Consequent vs All & Multi-Hide Sensitivity trên VALIDATION
            List<AssociationRuleEntity> bestRules = associationRuleRepository.findByMiningRunIdWithItems(bestRun.getId());
            List<MiningTransaction> trainDb = miningService.loadTransactionsForScope(dataset.getId(), mainPrId, bestRun.getTransactionMethod(), "TRAIN");
            List<MiningTransaction> valDb = miningService.loadTransactionsForScope(dataset.getId(), mainPrId, bestRun.getTransactionMethod(), "VALIDATION");
            List<MiningTransaction> testDb = miningService.loadTransactionsForScope(dataset.getId(), mainPrId, bestRun.getTransactionMethod(), "TEST");

            ModelEvaluationService.BaselineModels baselines = evaluationService.buildBaselineModels(trainDb);
            List<Set<String>> valSets = toCodeSets(valDb);
            List<Set<String>> testSets = toCodeSets(testDb);

            writeRankingAblationCsv(runDir.resolve("ranking_ablation.csv"), bestRules, valSets, baselines);
            writeHideSensitivityAndBaselinesCsv(runDir.resolve("hide_ratio_sensitivity.csv"), bestRules, valSets, baselines);
            writeBaselineTestComparisonCsv(runDir.resolve("baseline_comparison.csv"), bestRules, testSets, baselines);

            // Bootstrap 95% CI trên TEST (200 resamples theo bệnh nhân)
            Map<String, Object> bootstrapCi = computeBootstrapCiOnTest(bestRules, testDb, baselines, 200, seed);
            mapper.writeValue(runDir.resolve("bootstrap_ci.json").toFile(), bootstrapCi);

            // Phê duyệt & kích hoạt mô hình chiến thắng nếu chưa có hoặc cập nhật mô hình mới
            String verCode = "v2.0-" + bestRun.getAlgorithmName() + "-" + bestRun.getTransactionMethod() + "-DEMO";
            ModelVersion mv = modelVersionService.createFromRun(bestRun.getId(), verCode, winner.rationale(), "admin");
            modelVersionService.approveModel(mv.getId(), winner.rationale(), "admin");
            modelVersionService.activateModel(mv.getId(), winner.rationale(), "admin");
        }

        // 7. 5-Fold Group Cross-Validation grouped by subject_id (ADMISSION & TEMPORAL)
        writeGroupKFoldCsv(runDir.resolve("kfold_cv_results.csv"), dataset.getId(), mainPrId, minSupportCount, maxItemsetSize, seed);

        // 8. Scalability Experiment (25%, 50%, 75%, 100% bệnh nhân tập TRAIN)
        writeScalabilityCsv(runDir.resolve("scalability_results.csv"), dataset.getId(), mainPrId, minSupportCount, maxItemsetSize);

        // 9. Xuất toàn bộ kết quả thực nghiệm chính (vào cả experiments/runs/<expCode>/ và experiments/results/)
        writeComparisonFiles(runDir, fullGridRows, mapper);
        writeComparisonFiles(resultsDir, fullGridRows, mapper);

        Map<String, Object> expSummary = new LinkedHashMap<>();
        expSummary.put("experimentCode", expCode);
        expSummary.put("datasetId", dataset.getId());
        expSummary.put("preprocessingRunId", mainPr.getId());
        expSummary.put("gridCombinationsEvaluated", fullGridRows.size());
        expSummary.put("equivalenceViolations", equivalenceViolations);
        expSummary.put("bestRunCode", bestRun != null ? bestRun.getRunCode() : "NONE");
        expSummary.put("bestAlgorithm", bestRun != null ? bestRun.getAlgorithmName() : "NONE");
        expSummary.put("bestMethod", bestRun != null ? bestRun.getTransactionMethod() : "NONE");
        expSummary.put("bestRationale", winner != null ? winner.rationale() : "");
        mapper.writeValue(runDir.resolve("experiment_summary.json").toFile(), expSummary);

        expEntity.setSummaryJson(mapper.writeValueAsString(expSummary));
        expEntity.setStatus("COMPLETED");
        expEntity.setCompletedAt(LocalDateTime.now());
        experimentRunRepository.save(expEntity);

        System.out.println("EXPERIMENT_COMPLETED: code=" + expCode
                + ", gridRows=" + fullGridRows.size()
                + ", equivalenceViolations=" + equivalenceViolations
                + ", bestRun=" + (bestRun != null ? bestRun.getRunCode() : "NONE"));
        int exitCode = SpringApplication.exit(applicationContext, () -> 0);
        System.exit(exitCode);
    }

    private BenchmarkResult benchmarkAlgorithm(AssociationMiningAlgorithm algo, List<Transaction> txs, MiningConfig cfg, int iterations) {
        double[] timesMs = new double[iterations];
        double[] itemsetTimesMs = new double[iterations];
        long[] memBytes = new long[iterations];
        MiningResult last = null;
        Runtime rt = Runtime.getRuntime();
        for (int i = 0; i < iterations; i++) {
            long memBefore = rt.totalMemory() - rt.freeMemory();
            long t0 = System.nanoTime();
            last = algo.mine(txs, cfg);
            long t1 = System.nanoTime();
            long memAfter = rt.totalMemory() - rt.freeMemory();
            timesMs[i] = (t1 - t0) / 1_000_000.0;
            itemsetTimesMs[i] = last.getItemsetMiningMs();
            memBytes[i] = Math.max(last.getMemoryUsedBytes(), Math.max(0L, memAfter - memBefore));
        }
        Arrays.sort(timesMs);
        Arrays.sort(itemsetTimesMs);
        Arrays.sort(memBytes);
        BenchmarkResult br = new BenchmarkResult();
        br.algorithmName = algo.getAlgorithmName();
        br.sampleResult = last;
        br.medianMs = timesMs[iterations / 2];
        br.medianItemsetMs = itemsetTimesMs[iterations / 2];
        br.minMs = timesMs[0];
        br.maxMs = timesMs[iterations - 1];
        double q1 = timesMs[iterations / 4];
        double q3 = timesMs[(3 * iterations) / 4];
        br.iqrMs = Math.max(0.0, q3 - q1);
        br.medianMemBytes = memBytes[iterations / 2];
        return br;
    }

    private Map<String, Object> compareBaseFluidsAblation(
            Long datasetId, Long withBasePrId, Long noBasePrId, int minSupportCount, int maxItemsetSize) {
        FPGrowthAlgorithm fp = new FPGrowthAlgorithm();
        MiningConfig cfg = new MiningConfig(0.10, 0.50, 1.2, minSupportCount, maxItemsetSize);
        List<MiningTransaction> withBaseTx = miningService.loadTransactionsForScope(datasetId, withBasePrId, "ADMISSION", "TRAIN");
        List<MiningTransaction> noBaseTx = miningService.loadTransactionsForScope(datasetId, noBasePrId, "ADMISSION", "TRAIN");
        MiningResult resWithBase = fp.mine(toDomainTransactions(withBaseTx), cfg);
        MiningResult resNoBase = fp.mine(toDomainTransactions(noBaseTx), cfg);

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("minSupport", 0.10);
        map.put("minConfidence", 0.50);
        map.put("minLift", 1.2);
        map.put("withBaseFluidsTransactions", withBaseTx.size());
        map.put("withBaseFluidsItemsets", resWithBase.getFrequentItemsets().size());
        map.put("withBaseFluidsRules", resWithBase.getRules().size());
        map.put("excludeBaseFluidsTransactions", noBaseTx.size());
        map.put("excludeBaseFluidsItemsets", resNoBase.getFrequentItemsets().size());
        map.put("excludeBaseFluidsRules", resNoBase.getRules().size());
        return map;
    }

    private void writeRankingAblationCsv(
            Path path, List<AssociationRuleEntity> rules, List<Set<String>> valSets, ModelEvaluationService.BaselineModels baselines) throws Exception {
        try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(
                     "ranking_strategy", "rule_filter", "precision_at_5", "recall_at_5", "hit_rate_at_5",
                     "f1_at_5", "macro_f1_at_5", "mrr", "ndcg_at_5", "query_coverage", "item_coverage").build())) {
            for (boolean singleCon : List.of(false, true)) {
                String filterLabel = singleCon ? "SINGLE_CONSEQUENT" : "ALL_CONSEQUENTS";
                for (ModelEvaluationService.RankingStrategy strat : ModelEvaluationService.RankingStrategy.values()) {
                    ModelEvaluationService.EvalSummary s = evaluationService.runMaskedItemEvaluation(
                            valSets, rules, baselines, 5, strat, 0.30, false, singleCon);
                    p.printRecord(strat.name(), filterLabel, round4(s.precision), round4(s.recall), round4(s.hitRate),
                            round4(s.f1), round4(s.macroF1), round4(s.mrr), round4(s.ndcg),
                            round4(s.queryCoverage), round4(s.itemCoverage));
                }
            }
        }
    }

    private void writeHideSensitivityAndBaselinesCsv(
            Path path, List<AssociationRuleEntity> rules, List<Set<String>> valSets, ModelEvaluationService.BaselineModels baselines) throws Exception {
        try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(
                     "hide_mode", "k", "arm_precision", "arm_recall", "arm_f1", "arm_ndcg",
                     "pop_precision", "cooc_precision", "jaccard_precision", "condprob_precision", "cosine_precision").build())) {
            List<Double> ratios = List.of(-1.0, 0.10, 0.30, 0.50);
            for (double r : ratios) {
                boolean hideOne = r < 0;
                String mode = hideOne ? "HIDE_1" : String.format("HIDE_%dPCT", Math.round(r * 100));
                for (int k : List.of(3, 5, 10)) {
                    ModelEvaluationService.EvalSummary s = evaluationService.runMaskedItemEvaluation(
                            valSets, rules, baselines, k, ModelEvaluationService.RankingStrategy.LIFT_X_CONF,
                            hideOne ? 0.0 : r, hideOne, false);
                    p.printRecord(mode, k, round4(s.precision), round4(s.recall), round4(s.f1), round4(s.ndcg),
                            round4(s.baselinePopPrecision), round4(s.baselineCoocPrecision),
                            round4(s.baselineJaccardPrecision), round4(s.baselineCondProbPrecision),
                            round4(s.baselineCosinePrecision));
                }
            }
        }
    }

    private void writeBaselineTestComparisonCsv(
            Path path, List<AssociationRuleEntity> rules, List<Set<String>> testSets, ModelEvaluationService.BaselineModels baselines) throws Exception {
        try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(
                     "k", "model", "precision", "recall", "hit_rate", "f1", "mrr", "ndcg").build())) {
            for (int k : List.of(3, 5, 10)) {
                ModelEvaluationService.EvalSummary s = evaluationService.runMaskedItemEvaluation(
                        testSets, rules, baselines, k, ModelEvaluationService.RankingStrategy.LIFT_X_CONF, 0.30, false, false);
                p.printRecord(k, "ARM (LIFT_X_CONF)", round4(s.precision), round4(s.recall), round4(s.hitRate), round4(s.f1), round4(s.mrr), round4(s.ndcg));
                writeBaselineRow(p, k, "Popularity", s.baselinePopMetrics);
                writeBaselineRow(p, k, "PairwiseCooccurrence", s.baselineCoocMetrics);
                writeBaselineRow(p, k, "Jaccard", s.baselineJaccardMetrics);
                writeBaselineRow(p, k, "ConditionalProbability", s.baselineCondProbMetrics);
                writeBaselineRow(p, k, "Cosine", s.baselineCosineMetrics);
            }
        }
    }

    private void writeBaselineRow(CSVPrinter p, int k, String name, ModelEvaluationService.BaselineMetrics m) throws Exception {
        if (m == null) return;
        p.printRecord(k, name, round4(m.precision()), round4(m.recall()), round4(m.hitRate()), round4(m.f1()), round4(m.mrr()), round4(m.ndcg()));
    }

    private Map<String, Object> computeBootstrapCiOnTest(
            List<AssociationRuleEntity> rules, List<MiningTransaction> testDb,
            ModelEvaluationService.BaselineModels baselines, int resamples, long seed) {
        Map<Long, List<Set<String>>> byPatient = new TreeMap<>();
        for (MiningTransaction tx : testDb) {
            Set<String> set = tx.getItems().stream().map(MiningTransactionItem::getDrugCode).collect(Collectors.toCollection(TreeSet::new));
            byPatient.computeIfAbsent(tx.getSubjectId(), k -> new ArrayList<>()).add(set);
        }
        List<Long> patients = new ArrayList<>(byPatient.keySet());
        Random rng = new Random(seed);
        List<Double> armF1s = new ArrayList<>();
        List<Double> deltaPrecVsPop = new ArrayList<>();
        List<Double> deltaPrecVsCooc = new ArrayList<>();

        for (int b = 0; b < resamples && !patients.isEmpty(); b++) {
            List<Set<String>> sampleSets = new ArrayList<>();
            for (int i = 0; i < patients.size(); i++) {
                Long pid = patients.get(rng.nextInt(patients.size()));
                sampleSets.addAll(byPatient.get(pid));
            }
            ModelEvaluationService.EvalSummary s = evaluationService.runMaskedItemEvaluation(
                    sampleSets, rules, baselines, 5, ModelEvaluationService.RankingStrategy.LIFT_X_CONF, 0.30, false, false);
            armF1s.add(s.f1);
            deltaPrecVsPop.add(s.precision - s.baselinePopPrecision);
            deltaPrecVsCooc.add(s.precision - s.baselineCoocPrecision);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("resamples", resamples);
        out.put("testPatientsCount", patients.size());
        out.put("armF1At5_95CI", ciInterval(armF1s));
        out.put("deltaPrecisionAt5_vs_Popularity_95CI", ciInterval(deltaPrecVsPop));
        out.put("deltaPrecisionAt5_vs_Cooccurrence_95CI", ciInterval(deltaPrecVsCooc));
        return out;
    }

    private Map<String, Double> ciInterval(List<Double> values) {
        Map<String, Double> ci = new LinkedHashMap<>();
        if (values.isEmpty()) return ci;
        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int lo = Math.max(0, (int) Math.floor(0.025 * (sorted.size() - 1)));
        int hi = Math.min(sorted.size() - 1, (int) Math.ceil(0.975 * (sorted.size() - 1)));
        double mean = sorted.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        ci.put("mean", round4(mean));
        ci.put("ci_lower_95", round4(sorted.get(lo)));
        ci.put("ci_upper_95", round4(sorted.get(hi)));
        return ci;
    }

    private void writeGroupKFoldCsv(
            Path path, Long datasetId, Long prId, int minSupportCount, int maxItemsetSize, long seed) throws Exception {
        FPGrowthAlgorithm fp = new FPGrowthAlgorithm();
        try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(
                     "method", "fold", "train_tx", "eval_tx", "rules", "precision_at_5", "recall_at_5", "f1_at_5", "ndcg_at_5", "relaxed_retention").build())) {
            for (String method : List.of("ADMISSION", "TEMPORAL")) {
                List<MiningTransaction> all = miningService.loadTransactionsForScope(datasetId, prId, method, "ALL");
                List<Long> patients = all.stream().map(MiningTransaction::getSubjectId).distinct().sorted().collect(Collectors.toList());
                Collections.shuffle(patients, new Random(seed));
                int folds = 5;
                Map<Long, Integer> patientFold = new HashMap<>();
                for (int i = 0; i < patients.size(); i++) patientFold.put(patients.get(i), i % folds);

                for (int f = 0; f < folds; f++) {
                    final int targetFold = f;
                    List<MiningTransaction> trainFold = all.stream().filter(t -> patientFold.get(t.getSubjectId()) != targetFold).toList();
                    List<MiningTransaction> evalFold = all.stream().filter(t -> patientFold.get(t.getSubjectId()) == targetFold).toList();
                    MiningConfig cfg = new MiningConfig(0.10, 0.50, 1.2, minSupportCount, maxItemsetSize);
                    MiningResult mr = fp.mine(toDomainTransactions(trainFold), cfg);
                    List<AssociationRuleEntity> rules = toTransientRuleEntities(mr.getRules());
                    List<Set<String>> evalSets = toCodeSets(evalFold);
                    ModelEvaluationService.RetentionSummary ret = evaluationService.evaluateRuleRetention(rules, evalSets, "VALIDATION", 0.50, minSupportCount);
                    ModelEvaluationService.EvalSummary es = evaluationService.runMaskedItemEvaluation(
                            evalSets, rules, evaluationService.buildBaselineModels(trainFold), 5,
                            ModelEvaluationService.RankingStrategy.LIFT_X_CONF, 0.30, false, false);
                    p.printRecord(method, f + 1, trainFold.size(), evalFold.size(), rules.size(),
                            round4(es.precision), round4(es.recall), round4(es.f1), round4(es.ndcg), round4(ret.relaxedRetentionRate));
                }
            }
        }
    }

    private void writeScalabilityCsv(
            Path path, Long datasetId, Long prId, int minSupportCount, int maxItemsetSize) throws Exception {
        AprioriAlgorithm ap = new AprioriAlgorithm();
        FPGrowthAlgorithm fp = new FPGrowthAlgorithm();
        List<MiningTransaction> trainAll = miningService.loadTransactionsForScope(datasetId, prId, "TEMPORAL", "TRAIN");
        List<Long> patients = trainAll.stream().map(MiningTransaction::getSubjectId).distinct().sorted().toList();
        try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(
                     "fraction_pct", "patients", "transactions", "algorithm", "median_ms", "iqr_ms", "itemsets", "rules").build())) {
            for (int pct : List.of(25, 50, 75, 100)) {
                int take = Math.max(1, (int) Math.round(patients.size() * (pct / 100.0)));
                Set<Long> subPatients = new HashSet<>(patients.subList(0, take));
                List<Transaction> subTx = toDomainTransactions(trainAll.stream().filter(t -> subPatients.contains(t.getSubjectId())).toList());
                MiningConfig cfg = new MiningConfig(0.08, 0.50, 1.2, minSupportCount, maxItemsetSize);
                for (AssociationMiningAlgorithm algo : List.of(ap, fp)) {
                    BenchmarkResult br = benchmarkAlgorithm(algo, subTx, cfg, BENCH_ITERS);
                    p.printRecord(pct, take, subTx.size(), algo.getAlgorithmName(), round3(br.medianMs), round3(br.iqrMs),
                            br.sampleResult.getFrequentItemsets().size(), br.sampleResult.getRules().size());
                }
            }
        }
    }

    private void writeComparisonFiles(Path dir, List<Map<String, Object>> rows, ObjectMapper mapper) throws Exception {
        mapper.writeValue(dir.resolve("experiment_comparison.json").toFile(), rows);
        if (rows.isEmpty()) return;
        String[] headers = rows.get(0).keySet().toArray(new String[0]);
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve("experiment_comparison.csv"), StandardCharsets.UTF_8);
             CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(headers).build())) {
            for (Map<String, Object> r : rows) {
                p.printRecord(r.values());
            }
        }
    }

    private List<Transaction> toDomainTransactions(List<MiningTransaction> dbTxs) {
        return dbTxs.stream()
                .map(t -> new Transaction(
                        t.getTransactionCode(), t.getSubjectId(), t.getHadmId(), t.getSplitSet(),
                        t.getItems().stream().map(MiningTransactionItem::getDrugCode).collect(Collectors.toSet())))
                .toList();
    }

    private List<Set<String>> toCodeSets(List<MiningTransaction> dbTxs) {
        return dbTxs.stream()
                .map(tx -> {
                    Set<String> s = new TreeSet<>();
                    for (MiningTransactionItem it : tx.getItems()) s.add(it.getDrugCode());
                    return s;
                })
                .toList();
    }

    private List<AssociationRuleEntity> toTransientRuleEntities(List<AssociationRule> domainRules) {
        List<AssociationRuleEntity> out = new ArrayList<>(domainRules.size());
        for (AssociationRule r : domainRules) {
            AssociationRuleEntity e = new AssociationRuleEntity();
            e.setAntecedentKey(r.getAntecedentKey());
            e.setConsequentKey(r.getConsequentKey());
            e.setAntecedentSize(r.getAntecedent().size());
            e.setConsequentSize(r.getConsequent().size());
            e.setSupportCount(r.getSupportCount());
            e.setSupport(r.getSupport());
            e.setConfidence(r.getConfidence());
            e.setLift(r.getLift());
            e.setLeverage(r.getLeverage());
            e.setConviction(RuleMetricsCalculator.toDbFiniteConviction(r.getConviction()));
            for (String c : r.getAntecedent()) {
                AssociationRuleItem it = new AssociationRuleItem();
                it.setRule(e);
                it.setRoleType("ANTECEDENT");
                it.setDrugCode(c);
                it.setDrugName(c);
                e.getItems().add(it);
            }
            for (String c : r.getConsequent()) {
                AssociationRuleItem it = new AssociationRuleItem();
                it.setRule(e);
                it.setRoleType("CONSEQUENT");
                it.setDrugCode(c);
                it.setDrugName(c);
                e.getItems().add(it);
            }
            out.add(e);
        }
        return out;
    }

    private List<Double> toDoubleList(Object obj) {
        if (!(obj instanceof List<?> list)) return Collections.emptyList();
        List<Double> res = new ArrayList<>(list.size());
        for (Object item : list) res.add(((Number) item).doubleValue());
        return res;
    }

    private double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private static class BenchmarkResult {
        String algorithmName;
        MiningResult sampleResult;
        double medianMs, medianItemsetMs, iqrMs, minMs, maxMs;
        long medianMemBytes;
    }
}
