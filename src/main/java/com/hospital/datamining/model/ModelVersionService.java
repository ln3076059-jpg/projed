package com.hospital.datamining.model;

import com.hospital.entity.EvaluationResult;
import com.hospital.entity.MiningRun;
import com.hospital.entity.ModelVersion;
import com.hospital.entity.SplitManifest;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.EvaluationResultRepository;
import com.hospital.repository.MiningRunRepository;
import com.hospital.repository.ModelVersionRepository;
import com.hospital.repository.SplitManifestRepository;
import com.hospital.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ModelVersionService {

    private final ModelVersionRepository modelVersionRepository;
    private final MiningRunRepository miningRunRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final SplitManifestRepository splitManifestRepository;
    private final AuditLogService auditLogService;

    public ModelVersionService(
            ModelVersionRepository modelVersionRepository,
            MiningRunRepository miningRunRepository,
            EvaluationResultRepository evaluationResultRepository,
            SplitManifestRepository splitManifestRepository,
            AuditLogService auditLogService) {
        this.modelVersionRepository = modelVersionRepository;
        this.miningRunRepository = miningRunRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.splitManifestRepository = splitManifestRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ModelVersion createFromRun(Long miningRunId, String versionCode, String rationale, String username) {
        MiningRun run = miningRunRepository.findById(miningRunId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lần chạy ID=" + miningRunId));
        if (!"COMPLETED".equals(run.getStatus())) {
            throw new BusinessValidationException("Chỉ có thể đóng gói mô hình từ lần chạy COMPLETED.");
        }
        if (!"TRAIN".equalsIgnoreCase(run.getSplitScope())) {
            throw new BusinessValidationException("Chống rò rỉ dữ liệu: Chỉ cho phép đóng gói mô hình từ lần chạy trên tập TRAIN (hiện tại: " + run.getSplitScope() + ").");
        }

        List<EvaluationResult> evals = evaluationResultRepository.findByMiningRunIdOrderByEvalScopeAscKValueAsc(miningRunId);
        EvaluationResult valAt5 = evals.stream()
                .filter(e -> "VALIDATION".equals(e.getEvalScope()) && e.getKValue() == 5)
                .findFirst().orElse(null);
        EvaluationResult testAt5 = evals.stream()
                .filter(e -> "TEST".equals(e.getEvalScope()) && e.getKValue() == 5)
                .findFirst().orElse(null);

        ModelVersion mv = new ModelVersion();
        mv.setVersionCode(versionCode != null && !versionCode.isBlank()
                ? versionCode.trim()
                : "MODEL-" + run.getAlgorithmName() + "-" + run.getId());
        mv.setMiningRunId(run.getId());
        mv.setDatasetId(run.getDatasetId());
        mv.setDatasetVersionId(run.getDatasetVersionId());
        mv.setPreprocessingRunId(run.getPreprocessingRunId());
        mv.setSplitManifestId(run.getSplitManifestId());
        mv.setMappingVersionTag(run.getPreprocessingRunId() != null ? "PR-" + run.getPreprocessingRunId() : "LEGACY");
        mv.setAlgorithmName(run.getAlgorithmName());
        mv.setMinSupport(run.getMinSupport());
        mv.setMinConfidence(run.getMinConfidence());
        mv.setMinLift(run.getMinLift());
        mv.setRuleCount(run.getRuleCount());
        mv.setValidationEvalId(valAt5 != null ? valAt5.getId() : null);
        mv.setTestEvalId(testAt5 != null ? testAt5.getId() : null);
        mv.setValidationF1At5(valAt5 != null ? valAt5.getF1AtK() : null);
        mv.setTestF1At5(testAt5 != null ? testAt5.getF1AtK() : null);
        mv.setLifecycleStatus(testAt5 != null ? "TESTED" : (valAt5 != null ? "VALIDATED" : "DRAFT"));
        mv.setSelectionRationale(rationale);
        mv.setIsActive(false);
        mv = modelVersionRepository.save(mv);

        auditLogService.log(username, "CREATE_MODEL_VERSION", "ModelVersion#" + mv.getId(), mv.getVersionCode());
        return mv;
    }

    @Transactional
    public ModelVersion updateModelInfo(Long id, String versionCode, String rationale, String username) {
        ModelVersion mv = modelVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên bản mô hình ID=" + id));
        if (versionCode != null && !versionCode.isBlank()) {
            mv.setVersionCode(versionCode.trim());
        }
        mv.setSelectionRationale(rationale);
        mv = modelVersionRepository.save(mv);
        auditLogService.log(username, "UPDATE_MODEL_VERSION", "ModelVersion#" + mv.getId(), mv.getVersionCode());
        return mv;
    }

    @Transactional
    public ModelVersion approveModel(Long modelId, String rationale, String username) {
        ModelVersion target = modelVersionRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên bản mô hình ID=" + modelId));
        validatePublicationGates(target);
        if (rationale != null && !rationale.isBlank()) {
            target.setSelectionRationale(rationale);
        }
        target.setLifecycleStatus("APPROVED");
        target.setApprovedBy(username);
        target.setApprovedAt(LocalDateTime.now());
        target = modelVersionRepository.save(target);
        auditLogService.log(username, "APPROVE_MODEL", "ModelVersion#" + target.getId(), target.getVersionCode());
        return target;
    }

    @Transactional
    public void deleteModel(Long id, String username) {
        ModelVersion mv = modelVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên bản mô hình ID=" + id));
        if (Boolean.TRUE.equals(mv.getIsActive()) || "ACTIVE".equals(mv.getLifecycleStatus())) {
            throw new BusinessValidationException("Không thể xóa phiên bản mô hình đang kích hoạt.");
        }
        String code = mv.getVersionCode();
        modelVersionRepository.delete(mv);
        auditLogService.log(username, "DELETE_MODEL_VERSION", "ModelVersion#" + id, code);
    }

    @Transactional
    public synchronized ModelVersion activateModel(Long modelId, String rationale, String username) {
        ModelVersion target = modelVersionRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên bản mô hình ID=" + modelId));

        validatePublicationGates(target);

        archiveCurrentlyActiveModels();

        if (rationale != null && !rationale.isBlank()) {
            target.setSelectionRationale(rationale);
        }
        if (target.getApprovedAt() == null) {
            target.setApprovedBy(username);
            target.setApprovedAt(LocalDateTime.now());
        }
        target.setLifecycleStatus("ACTIVE");
        target.setIsActive(true);
        target.setActivatedBy(username);
        target.setActivatedAt(LocalDateTime.now());
        target = modelVersionRepository.save(target);

        auditLogService.log(username, "ACTIVATE_MODEL", "ModelVersion#" + target.getId(), target.getVersionCode());
        return target;
    }

    @Transactional
    public synchronized ModelVersion rollbackToPrevious(String rationale, String username) {
        ModelVersion previous = modelVersionRepository
                .findTopByIsActiveFalseAndApprovedAtIsNotNullOrderByActivatedAtDesc()
                .orElseThrow(() -> new BusinessValidationException("Không tìm thấy phiên bản mô hình đã duyệt trước đó để rollback."));
        validatePublicationGates(previous);
        archiveCurrentlyActiveModels();

        previous.setLifecycleStatus("ACTIVE");
        previous.setIsActive(true);
        previous.setActivatedBy(username);
        previous.setActivatedAt(LocalDateTime.now());
        if (rationale != null && !rationale.isBlank()) {
            previous.setSelectionRationale((previous.getSelectionRationale() != null ? previous.getSelectionRationale() + " | " : "")
                    + "Rollback: " + rationale);
        }
        previous = modelVersionRepository.save(previous);
        auditLogService.log(username, "ROLLBACK_MODEL", "ModelVersion#" + previous.getId(), previous.getVersionCode());
        return previous;
    }

    private void archiveCurrentlyActiveModels() {
        List<ModelVersion> all = modelVersionRepository.findAll();
        for (ModelVersion m : all) {
            if (Boolean.TRUE.equals(m.getIsActive()) || "ACTIVE".equals(m.getLifecycleStatus())) {
                m.setIsActive(false);
                m.setLifecycleStatus("ARCHIVED");
                m.setArchivedAt(LocalDateTime.now());
                modelVersionRepository.save(m);
            }
        }
    }

    private void validatePublicationGates(ModelVersion target) {
        MiningRun run = miningRunRepository.findById(target.getMiningRunId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy MiningRun#" + target.getMiningRunId()));
        if (!"COMPLETED".equals(run.getStatus())) {
            throw new BusinessValidationException("Chỉ có thể phê duyệt/kích hoạt mô hình từ lần chạy COMPLETED.");
        }
        if (!"TRAIN".equalsIgnoreCase(run.getSplitScope())) {
            throw new BusinessValidationException("Vi phạm rò rỉ dữ liệu: Mô hình không được khai phá thuần túy trên tập TRAIN.");
        }
        if (target.getSplitManifestId() != null) {
            SplitManifest sm = splitManifestRepository.findById(target.getSplitManifestId()).orElse(null);
            if (sm != null && !Boolean.TRUE.equals(sm.getDisjointVerified())) {
                throw new BusinessValidationException("Split manifest chưa vượt qua kiểm chứng tách biệt bệnh nhân.");
            }
        }
        List<EvaluationResult> evals = evaluationResultRepository.findByMiningRunIdOrderByEvalScopeAscKValueAsc(run.getId());
        EvaluationResult valAt5 = evals.stream()
                .filter(e -> "VALIDATION".equals(e.getEvalScope()) && e.getKValue() == 5)
                .findFirst().orElse(null);
        EvaluationResult testAt5 = evals.stream()
                .filter(e -> "TEST".equals(e.getEvalScope()) && e.getKValue() == 5)
                .findFirst().orElse(null);
        if (valAt5 == null || testAt5 == null) {
            throw new BusinessValidationException("Yêu cầu hoàn tất đánh giá trên cả VALIDATION và TEST trước khi phê duyệt/kích hoạt mô hình.");
        }
        target.setValidationEvalId(valAt5.getId());
        target.setTestEvalId(testAt5.getId());
        target.setValidationF1At5(valAt5.getF1AtK());
        target.setTestF1At5(testAt5.getF1AtK());
    }
}
