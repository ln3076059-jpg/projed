package com.hospital.datamining.model;

import com.hospital.entity.EvaluationResult;
import com.hospital.entity.MiningRun;
import com.hospital.entity.ModelVersion;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.EvaluationResultRepository;
import com.hospital.repository.MiningRunRepository;
import com.hospital.repository.ModelVersionRepository;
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
    private final AuditLogService auditLogService;

    public ModelVersionService(
            ModelVersionRepository modelVersionRepository,
            MiningRunRepository miningRunRepository,
            EvaluationResultRepository evaluationResultRepository,
            AuditLogService auditLogService) {
        this.modelVersionRepository = modelVersionRepository;
        this.miningRunRepository = miningRunRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ModelVersion createFromRun(Long miningRunId, String versionCode, String rationale, String username) {
        MiningRun run = miningRunRepository.findById(miningRunId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lần chạy ID=" + miningRunId));
        if (!"COMPLETED".equals(run.getStatus())) {
            throw new BusinessValidationException("Chỉ có thể đóng gói mô hình từ lần chạy COMPLETED.");
        }

        List<EvaluationResult> evals = evaluationResultRepository.findByMiningRunIdOrderByEvalScopeAscKValueAsc(miningRunId);
        Double valF1At5 = evals.stream()
                .filter(e -> "VALIDATION".equals(e.getEvalScope()) && e.getKValue() == 5)
                .map(EvaluationResult::getF1AtK).findFirst().orElse(null);
        Double testF1At5 = evals.stream()
                .filter(e -> "TEST".equals(e.getEvalScope()) && e.getKValue() == 5)
                .map(EvaluationResult::getF1AtK).findFirst().orElse(null);

        ModelVersion mv = new ModelVersion();
        mv.setVersionCode(versionCode != null && !versionCode.isBlank()
                ? versionCode.trim()
                : "MODEL-" + run.getAlgorithmName() + "-" + run.getId());
        mv.setMiningRunId(run.getId());
        mv.setDatasetId(run.getDatasetId());
        mv.setAlgorithmName(run.getAlgorithmName());
        mv.setMinSupport(run.getMinSupport());
        mv.setMinConfidence(run.getMinConfidence());
        mv.setMinLift(run.getMinLift());
        mv.setRuleCount(run.getRuleCount());
        mv.setValidationF1At5(valF1At5);
        mv.setTestF1At5(testF1At5);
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
    public void deleteModel(Long id, String username) {
        ModelVersion mv = modelVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên bản mô hình ID=" + id));
        if (Boolean.TRUE.equals(mv.getIsActive())) {
            throw new BusinessValidationException("Không thể xóa phiên bản mô hình đang kích hoạt.");
        }
        String code = mv.getVersionCode();
        modelVersionRepository.delete(mv);
        auditLogService.log(username, "DELETE_MODEL_VERSION", "ModelVersion#" + id, code);
    }

    @Transactional
    public ModelVersion activateModel(Long modelId, String rationale, String username) {
        ModelVersion target = modelVersionRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên bản mô hình ID=" + modelId));

        List<ModelVersion> all = modelVersionRepository.findAll();
        for (ModelVersion m : all) {
            if (Boolean.TRUE.equals(m.getIsActive())) {
                m.setIsActive(false);
                modelVersionRepository.save(m);
            }
        }

        if (rationale != null && !rationale.isBlank()) {
            target.setSelectionRationale(rationale);
        }
        target.setIsActive(true);
        target.setActivatedBy(username);
        target.setActivatedAt(LocalDateTime.now());
        target = modelVersionRepository.save(target);

        auditLogService.log(username, "ACTIVATE_MODEL", "ModelVersion#" + target.getId(), target.getVersionCode());
        return target;
    }
}
