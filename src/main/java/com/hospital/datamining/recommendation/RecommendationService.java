package com.hospital.datamining.recommendation;

import com.hospital.dto.RecommendationRequestDto;
import com.hospital.dto.RecommendationResponseDto;
import com.hospital.entity.*;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private static final String CLINICAL_DISCLAIMER =
            "Giới hạn diễn giải: Kết quả chỉ phản ánh tần suất đồng xuất hiện trong dữ liệu kê đơn lịch sử; "
            + "KHÔNG phải chỉ định điều trị, KHÔNG thay thế bác sĩ và việc không hiển thị tín hiệu bất lợi "
            + "không đồng nghĩa tổ hợp thuốc an toàn.";

    private final ModelVersionRepository modelVersionRepository;
    private final MiningRunRepository miningRunRepository;
    private final DatasetRepository datasetRepository;
    private final AssociationRuleRepository associationRuleRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final DrugInteractionSignalRepository interactionSignalRepository;
    private final RecommendationLogRepository recommendationLogRepository;
    private final UserRepository userRepository;

    public RecommendationService(
            ModelVersionRepository modelVersionRepository,
            MiningRunRepository miningRunRepository,
            DatasetRepository datasetRepository,
            AssociationRuleRepository associationRuleRepository,
            DrugMappingRepository drugMappingRepository,
            DrugInteractionSignalRepository interactionSignalRepository,
            RecommendationLogRepository recommendationLogRepository,
            UserRepository userRepository) {
        this.modelVersionRepository = modelVersionRepository;
        this.miningRunRepository = miningRunRepository;
        this.datasetRepository = datasetRepository;
        this.associationRuleRepository = associationRuleRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.interactionSignalRepository = interactionSignalRepository;
        this.recommendationLogRepository = recommendationLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public RecommendationResponseDto recommend(RecommendationRequestDto request, String username) {
        if (request.getSelectedDrugs() == null || request.getSelectedDrugs().isEmpty()) {
            throw new BusinessValidationException("Vui lòng chọn ít nhất một thuốc đầu vào.");
        }

        ModelVersion activeModel = null;
        Long runId = request.getMiningRunId();
        String modelLabel;

        if (runId == null) {
            activeModel = modelVersionRepository.findByIsActiveTrue()
                    .orElseThrow(() -> new BusinessValidationException(
                            "Chưa có phiên bản mô hình nào được kích hoạt. Quản trị viên cần chạy khai phá và kích hoạt mô hình."));
            runId = activeModel.getMiningRunId();
            modelLabel = activeModel.getVersionCode();
        } else {
            modelLabel = "RUN-" + runId;
        }

        final Long targetRunId = runId;
        MiningRun run = miningRunRepository.findById(targetRunId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mô hình khai phá ID=" + targetRunId));
        Dataset dataset = datasetRepository.findById(run.getDatasetId()).orElse(null);

        // Ánh xạ đầu vào (hỗ trợ cả drug_code như D0001 lẫn tên thuốc chuẩn hóa như ASPIRIN)
        List<DrugMapping> mappings = drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(run.getDatasetId());
        Map<String, DrugMapping> byCode = new HashMap<>();
        Map<String, DrugMapping> byNameUpper = new HashMap<>();
        for (DrugMapping m : mappings) {
            byCode.put(m.getDrugCode().toUpperCase(Locale.ROOT), m);
            byNameUpper.put(m.getCanonicalName().toUpperCase(Locale.ROOT), m);
        }

        Set<String> inputCodes = new LinkedHashSet<>();
        List<String> inputDisplayNames = new ArrayList<>();
        for (String rawInput : request.getSelectedDrugs()) {
            if (rawInput == null || rawInput.isBlank()) continue;
            String key = rawInput.trim().toUpperCase(Locale.ROOT);
            DrugMapping matched = byCode.getOrDefault(key, byNameUpper.get(key));
            if (matched != null) {
                inputCodes.add(matched.getDrugCode());
                inputDisplayNames.add(matched.getCanonicalName());
            } else {
                inputCodes.add(key);
                inputDisplayNames.add(key);
            }
        }

        List<AssociationRuleEntity> rules = associationRuleRepository.findByMiningRunIdWithItems(run.getId());
        Map<String, RecommendationResponseDto.RecommendationItemDto> aggregated = new LinkedHashMap<>();
        int matchedRuleCount = 0;

        for (AssociationRuleEntity rule : rules) {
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

            double score = rule.getLift() * rule.getConfidence();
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
                    dto.setSupport(rule.getSupport());
                    dto.setConfidence(rule.getConfidence());
                    dto.setLift(rule.getLift());
                    dto.setSupportCount(rule.getSupportCount());
                    dto.setScore(score);
                    dto.setEvidenceStatus(rule.getEvidenceStatus());
                    dto.setInteractionWarnings(findInteractionWarnings(inputDisplayNames, drugName));
                    aggregated.put(conCode, dto);
                }
            }
        }

        int limit = request.getLimit() > 0 ? request.getLimit() : 10;
        List<RecommendationResponseDto.RecommendationItemDto> ranked = aggregated.values().stream()
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(limit)
                .toList();

        RecommendationResponseDto response = new RecommendationResponseDto();
        response.setModelVersion(modelLabel);
        response.setAlgorithmName(run.getAlgorithmName());
        response.setDatasetSource(dataset != null ? dataset.getSourceName() + " (" + dataset.getVersionLabel() + ")" : "MIMIC-III Demo");
        response.setMiningRunId(run.getId());
        response.setInputDrugs(inputDisplayNames);
        response.setRecommendations(ranked);
        response.setClinicalDisclaimer(CLINICAL_DISCLAIMER);
        response.setMessage(ranked.isEmpty()
                ? "Không đủ dữ liệu luật kết hợp phù hợp cho tổ hợp thuốc đã chọn (ngưỡng hiện tại: Support >= "
                        + run.getMinSupport() + ", Confidence >= " + run.getMinConfidence() + ", Lift >= " + run.getMinLift() + ")."
                : "Tìm thấy " + ranked.size() + " thuốc thường đồng xuất hiện từ " + matchedRuleCount + " luật kết hợp phù hợp.");

        // Lưu nhật ký tra cứu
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

    private List<String> findInteractionWarnings(List<String> inputDrugNames, String candidateDrugName) {
        List<String> warnings = new ArrayList<>();
        for (String inputName : inputDrugNames) {
            List<DrugInteractionSignal> signals = interactionSignalRepository.findSignalsBetween(inputName, candidateDrugName);
            for (DrugInteractionSignal s : signals) {
                warnings.add("[" + s.getSourceName() + "] " + s.getDrugAName() + " + " + s.getDrugBName()
                        + ": " + s.getAdverseEvent()
                        + (s.getSeverityNote() != null ? " (" + s.getSeverityNote() + ")" : ""));
            }
        }
        return warnings;
    }
}
