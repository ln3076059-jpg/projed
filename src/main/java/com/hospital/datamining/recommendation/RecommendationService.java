package com.hospital.datamining.recommendation;

import com.hospital.datamining.preprocessing.DataPreprocessingService;
import com.hospital.dto.RecommendationRequestDto;
import com.hospital.dto.RecommendationResponseDto;
import com.hospital.entity.*;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private static final String CLINICAL_DISCLAIMER =
            "Giới hạn diễn giải: Kết quả chỉ phản ánh tần suất đồng xuất hiện trong dữ liệu kê đơn lịch sử; "
            + "KHÔNG phải chỉ định điều trị, KHÔNG thay thế quyết định chuyên môn của bác sĩ và việc không hiển thị tín hiệu bất lợi "
            + "không đồng nghĩa tổ hợp thuốc an toàn tuyệt đối.";

    private final ModelVersionRepository modelVersionRepository;
    private final MiningRunRepository miningRunRepository;
    private final DatasetRepository datasetRepository;
    private final AssociationRuleRepository associationRuleRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final VersionedDrugMappingRepository versionedDrugMappingRepository;
    private final DrugInteractionSignalRepository interactionSignalRepository;
    private final RecommendationLogRepository recommendationLogRepository;
    private final UserRepository userRepository;
    private final DataPreprocessingService preprocessingService;

    public RecommendationService(
            ModelVersionRepository modelVersionRepository,
            MiningRunRepository miningRunRepository,
            DatasetRepository datasetRepository,
            AssociationRuleRepository associationRuleRepository,
            DrugMappingRepository drugMappingRepository,
            VersionedDrugMappingRepository versionedDrugMappingRepository,
            DrugInteractionSignalRepository interactionSignalRepository,
            RecommendationLogRepository recommendationLogRepository,
            UserRepository userRepository,
            DataPreprocessingService preprocessingService) {
        this.modelVersionRepository = modelVersionRepository;
        this.miningRunRepository = miningRunRepository;
        this.datasetRepository = datasetRepository;
        this.associationRuleRepository = associationRuleRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.versionedDrugMappingRepository = versionedDrugMappingRepository;
        this.interactionSignalRepository = interactionSignalRepository;
        this.recommendationLogRepository = recommendationLogRepository;
        this.userRepository = userRepository;
        this.preprocessingService = preprocessingService;
    }

    @Transactional
    public RecommendationResponseDto recommend(RecommendationRequestDto request, String username) {
        boolean isAdmin = username != null && userRepository.findByUsername(username)
                .map(u -> u.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName())))
                .orElse(false);
        return recommend(request, username, isAdmin);
    }

    @Transactional
    public RecommendationResponseDto recommend(RecommendationRequestDto request, String username, boolean isAdmin) {
        if (request.getSelectedDrugs() == null || request.getSelectedDrugs().isEmpty()) {
            throw new BusinessValidationException("Vui lòng chọn ít nhất một thuốc đầu vào.");
        }

        ModelVersion activeModel = null;
        Long runId = request.getMiningRunId();
        String modelLabel;
        boolean experimentalMode = false;

        if (runId == null) {
            activeModel = modelVersionRepository.findByIsActiveTrue()
                    .orElseThrow(() -> new BusinessValidationException(
                            "Chưa có phiên bản mô hình nào được kích hoạt. Quản trị viên cần đánh giá và kích hoạt mô hình."));
            runId = activeModel.getMiningRunId();
            modelLabel = activeModel.getVersionCode();
        } else {
            if (!isAdmin) {
                throw new AccessDeniedException("Vai trò Bác sĩ chỉ được phép tra cứu trên phiên bản mô hình đang kích hoạt chính thức.");
            }
            Optional<ModelVersion> activeOpt = modelVersionRepository.findByIsActiveTrue();
            if (activeOpt.isPresent() && runId.equals(activeOpt.get().getMiningRunId())) {
                activeModel = activeOpt.get();
                modelLabel = activeModel.getVersionCode();
            } else {
                experimentalMode = true;
                modelLabel = "EXPERIMENTAL-RUN-" + runId;
            }
        }

        final Long targetRunId = runId;
        MiningRun run = miningRunRepository.findById(targetRunId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mô hình khai phá ID=" + targetRunId));
        Dataset dataset = datasetRepository.findById(run.getDatasetId()).orElse(null);

        // Nạp từ điển chuẩn hóa theo đúng preprocessing_run_id của lần chạy (tránh lệch mapping)
        Map<String, String> codeToName = new HashMap<>();
        Map<String, String> nameToCode = new HashMap<>();
        List<VersionedDrugMapping> vMappings = run.getPreprocessingRunId() != null
                ? versionedDrugMappingRepository.findByPreprocessingRunIdOrderByOccurrenceCountDesc(run.getPreprocessingRunId())
                : Collections.emptyList();
        if (!vMappings.isEmpty()) {
            for (VersionedDrugMapping m : vMappings) {
                codeToName.put(m.getDrugCode().toUpperCase(Locale.ROOT), m.getCanonicalName());
                nameToCode.put(m.getCanonicalName().toUpperCase(Locale.ROOT), m.getDrugCode());
            }
        } else {
            for (DrugMapping m : drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(run.getDatasetId())) {
                codeToName.put(m.getDrugCode().toUpperCase(Locale.ROOT), m.getCanonicalName());
                nameToCode.put(m.getCanonicalName().toUpperCase(Locale.ROOT), m.getDrugCode());
            }
        }

        Set<String> inputCodes = new LinkedHashSet<>();
        List<String> inputDisplayNames = new ArrayList<>();
        List<String> unmappedDrugs = new ArrayList<>();

        for (String rawInput : request.getSelectedDrugs()) {
            if (rawInput == null || rawInput.isBlank()) continue;
            String key = rawInput.trim().toUpperCase(Locale.ROOT);
            String matchedCode = codeToName.containsKey(key) ? key : nameToCode.get(key);
            if (matchedCode == null) {
                String norm = preprocessingService.normalizeDrugName(key);
                matchedCode = nameToCode.get(norm);
            }
            if (matchedCode != null) {
                inputCodes.add(matchedCode);
                inputDisplayNames.add(codeToName.getOrDefault(matchedCode, matchedCode));
            } else {
                unmappedDrugs.add(rawInput.trim());
            }
        }

        if (inputCodes.isEmpty()) {
            throw new BusinessValidationException(
                    "Không thuốc nào trong đầu vào khớp với từ điển chuẩn hóa của mô hình đang dùng ("
                            + String.join(", ", unmappedDrugs) + ").");
        }

        List<AssociationRuleEntity> rules = associationRuleRepository.findByMiningRunIdWithItems(run.getId());
        Map<String, RecommendationResponseDto.RecommendationItemDto> aggregated = new LinkedHashMap<>();
        int matchedRuleCount = 0;

        for (AssociationRuleEntity rule : rules) {
            if (request.isSingleConsequentOnly() && (rule.getConsequentSize() == null || rule.getConsequentSize() != 1)) {
                continue;
            }
            Set<String> antCodes = new HashSet<>();
            List<String> conCodes = new ArrayList<>();
            Map<String, String> conNames = new HashMap<>();

            for (AssociationRuleItem item : rule.getItems()) {
                if ("ANTECEDENT".equals(item.getRoleType())) {
                    antCodes.add(item.getDrugCode());
                } else {
                    conCodes.add(item.getDrugCode());
                    conNames.put(item.getDrugCode(), item.getDrugName());
                }
            }

            if (antCodes.isEmpty() || !inputCodes.containsAll(antCodes)) {
                continue;
            }
            boolean hasNewConsequent = conCodes.stream().anyMatch(c -> !inputCodes.contains(c));
            if (!hasNewConsequent) {
                continue;
            }
            matchedRuleCount++;

            double score = computeRuleScore(rule, request.getRankingStrategy());
            String ruleExpr = rule.getAntecedentNames() + " → " + rule.getConsequentNames();

            for (String conCode : conCodes) {
                if (inputCodes.contains(conCode)) continue;
                String drugName = conNames.getOrDefault(conCode, conCode);
                RecommendationResponseDto.RecommendationItemDto existing = aggregated.get(conCode);
                if (existing == null || score > existing.getScore()) {
                    RecommendationResponseDto.RecommendationItemDto dto = new RecommendationResponseDto.RecommendationItemDto();
                    dto.setDrugCode(conCode);
                    dto.setDrugName(drugName);
                    dto.setMatchedRule(ruleExpr);
                    dto.setAntecedentSize(rule.getAntecedentSize());
                    dto.setConsequentSize(rule.getConsequentSize());
                    dto.setSupport(rule.getSupport());
                    dto.setConfidence(rule.getConfidence());
                    dto.setLift(rule.getLift());
                    dto.setSupportCount(rule.getSupportCount());
                    dto.setScore(score);
                    dto.setEvidenceStatus(rule.getEvidenceStatus());
                    dto.setValidationEvidenceStatus(rule.getValidationEvidenceStatus());
                    dto.setTestEvidenceStatus(rule.getTestEvidenceStatus());
                    dto.setValidationConfidence(rule.getValidationConfidence());
                    dto.setValidationLift(rule.getValidationLift());
                    dto.setInteractionWarnings(findInteractionWarnings(inputDisplayNames, drugName));
                    aggregated.put(conCode, dto);
                }
            }
        }

        int limit = request.getLimit() > 0 ? Math.min(request.getLimit(), 30) : 10;
        List<RecommendationResponseDto.RecommendationItemDto> ranked = aggregated.values().stream()
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(limit)
                .toList();

        RecommendationResponseDto response = new RecommendationResponseDto();
        response.setModelVersion(modelLabel);
        response.setAlgorithmName(run.getAlgorithmName());
        response.setDatasetSource(dataset != null ? dataset.getSourceName() + " (" + dataset.getVersionLabel() + ")" : "MIMIC-III Demo");
        response.setMiningRunId(run.getId());
        response.setExperimentalMode(experimentalMode);
        if (activeModel != null) {
            response.setValidationF1At5(activeModel.getValidationF1At5());
            response.setTestF1At5(activeModel.getTestF1At5());
        }
        response.setInputDrugs(inputDisplayNames);
        response.setUnmappedDrugs(unmappedDrugs);
        response.setRecommendations(ranked);
        response.setClinicalDisclaimer(CLINICAL_DISCLAIMER);

        StringBuilder msg = new StringBuilder();
        if (experimentalMode) {
            msg.append("[CHẾ ĐỘ NGHIÊN CỨU - CHƯA KÍCH HOẠT CHÍNH THỨC] ");
        }
        if (ranked.isEmpty()) {
            msg.append("Không có luật kết hợp đạt ngưỡng cho tổ hợp thuốc đã chọn (Support >= ")
                    .append(run.getMinSupport()).append(", Confidence >= ").append(run.getMinConfidence())
                    .append(", Lift >= ").append(run.getMinLift()).append(").");
        } else {
            msg.append("Tìm thấy ").append(ranked.size()).append(" thuốc thường đồng xuất hiện từ ")
                    .append(matchedRuleCount).append(" luật kết hợp.");
        }
        if (!unmappedDrugs.isEmpty()) {
            msg.append(" Cảnh báo thuốc chưa khớp từ điển: ").append(String.join(", ", unmappedDrugs)).append(".");
        }
        response.setMessage(msg.toString());

        RecommendationLog log = new RecommendationLog();
        log.setModelVersionId(activeModel != null ? activeModel.getId() : null);
        if (username != null) {
            userRepository.findByUsername(username).ifPresent(u -> log.setUserId(u.getId()));
        }
        log.setInputDrugs(String.join(", ", inputDisplayNames));
        log.setMatchedRuleCount(matchedRuleCount);
        log.setReturnedDrugs(ranked.stream().map(RecommendationResponseDto.RecommendationItemDto::getDrugName)
                .collect(Collectors.joining(", ")));
        log.setCreatedAt(LocalDateTime.now());
        recommendationLogRepository.save(log);

        return response;
    }

    private double computeRuleScore(AssociationRuleEntity r, String strategy) {
        if ("CONFIDENCE".equalsIgnoreCase(strategy)) return r.getConfidence();
        if ("LIFT".equalsIgnoreCase(strategy)) return r.getLift();
        if ("CONF_LOG_SUPPORT".equalsIgnoreCase(strategy)) return r.getConfidence() * Math.log1p(r.getSupportCount());
        if ("CONF_LIFT_LOG_SUPPORT".equalsIgnoreCase(strategy)) return r.getConfidence() * r.getLift() * Math.log1p(r.getSupportCount());
        return r.getLift() * r.getConfidence();
    }

    private List<String> findInteractionWarnings(List<String> inputDrugNames, String candidateDrugName) {
        List<String> warnings = new ArrayList<>();
        for (String inputName : inputDrugNames) {
            List<DrugInteractionSignal> signals = interactionSignalRepository.findSignalsBetween(inputName, candidateDrugName);
            for (DrugInteractionSignal s : signals) {
                String srcId = s.getSourceId() != null ? s.getSourceId() : "N/A";
                String sigType = s.getSignalType() != null ? s.getSignalType() : "REFERENCE";
                warnings.add("[" + s.getSourceName() + " | " + srcId + " | " + sigType + "] "
                        + s.getDrugAName() + " + " + s.getDrugBName()
                        + ": " + s.getAdverseEvent()
                        + (s.getSeverityNote() != null ? " (" + s.getSeverityNote() + ")" : ""));
            }
        }
        return warnings;
    }
}
