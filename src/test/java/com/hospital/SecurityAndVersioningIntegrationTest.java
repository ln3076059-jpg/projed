package com.hospital;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.datamining.evaluation.ModelEvaluationService;
import com.hospital.datamining.model.MiningService;
import com.hospital.datamining.model.ModelVersionService;
import com.hospital.datamining.preprocessing.DataPreprocessingService;
import com.hospital.datamining.recommendation.RecommendationService;
import com.hospital.dto.MiningRequestDto;
import com.hospital.dto.RecommendationRequestDto;
import com.hospital.dto.RecommendationResponseDto;
import com.hospital.entity.*;
import com.hospital.exception.BusinessValidationException;
import com.hospital.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAndVersioningIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private DataPreprocessingService preprocessingService;
    @Autowired private PreprocessingRunRepository preprocessingRunRepository;
    @Autowired private SplitManifestRepository splitManifestRepository;
    @Autowired private MiningTransactionRepository miningTransactionRepository;
    @Autowired private MiningService miningService;
    @Autowired private ModelEvaluationService evaluationService;
    @Autowired private AssociationRuleRepository associationRuleRepository;
    @Autowired private ModelVersionService modelVersionService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private ModelVersionRepository modelVersionRepository;

    @Test
    void testImmutableVersioningZeroLeakageAndLifecycleRollback() throws Exception {
        Path csv = Files.createTempFile(Path.of("target"), "version_test_", ".csv");
        StringBuilder sb = new StringBuilder("row_id,subject_id,hadm_id,startdate,enddate,drug_type,drug,drug_name_generic,route\n");
        for (long p = 1; p <= 24; p++) {
            long hadm = 2000 + p;
            sb.append(p * 10 + 1).append(',').append(p).append(',').append(hadm).append(",2150-01-01 00:00:00,2150-01-03 00:00:00,MAIN,Aspirin,Aspirin,PO\n");
            sb.append(p * 10 + 2).append(',').append(p).append(',').append(hadm).append(",2150-01-01 00:00:00,2150-01-03 00:00:00,MAIN,Heparin,Heparin,IV\n");
            if (p % 2 == 0) {
                sb.append(p * 10 + 3).append(',').append(p).append(',').append(hadm).append(",2150-01-01 00:00:00,2150-01-02 00:00:00,MAIN,Influenza Vaccine,Influenza,IM\n");
            }
        }
        Files.writeString(csv, sb.toString());

        Dataset ds = preprocessingService.importFromCsvFile(csv, "Versioning Test DS", "PhysioNet", "v1", "test", "admin");
        DataQualityReport pr1 = preprocessingService.runVersionedPreprocessing(ds.getId(), "ADMISSION", true, 1, 30, 42L, "admin");
        DataQualityReport pr2 = preprocessingService.runVersionedPreprocessing(ds.getId(), "TEMPORAL", true, 1, 30, 42L, "admin");
        assertNotNull(pr1.getPreprocessingRunId());
        assertNotNull(pr2.getPreprocessingRunId());
        assertNotEquals(pr1.getPreprocessingRunId(), pr2.getPreprocessingRunId());

        // Cả 2 preprocessing runs vẫn còn nguyên giao dịch bất biến
        assertFalse(miningTransactionRepository.findWithItemsByPreprocessingRunAndMethod(pr1.getPreprocessingRunId(), "ADMISSION").isEmpty());
        assertFalse(miningTransactionRepository.findWithItemsByPreprocessingRunAndMethod(pr2.getPreprocessingRunId(), "TEMPORAL").isEmpty());

        // Split manifest khẳng định giao tập bệnh nhân bằng 0
        SplitManifest sm = splitManifestRepository.findByPreprocessingRunId(pr1.getPreprocessingRunId()).orElseThrow();
        assertTrue(sm.getDisjointVerified());

        // Chống rò rỉ: MiningRun trên ALL không thể đóng gói thành ModelVersion
        MiningRequestDto leakReq = new MiningRequestDto();
        leakReq.setDatasetId(ds.getId());
        leakReq.setPreprocessingRunId(pr1.getPreprocessingRunId());
        leakReq.setTransactionMethod("ADMISSION");
        leakReq.setSplitScope("ALL");
        leakReq.setMinSupport(0.20);
        leakReq.setMinConfidence(0.50);
        leakReq.setMinLift(1.0);
        leakReq.setMinSupportCount(2);
        leakReq.setMaxItemsetSize(3);
        MiningRun allRun = miningService.executeMiningRun(miningService.createPendingRun("FP_GROWTH", leakReq, "admin").getId());
        assertThrows(BusinessValidationException.class,
                () -> modelVersionService.createFromRun(allRun.getId(), "LEAKY-MODEL", "Should fail", "admin"));

        // Chạy hợp lệ trên TRAIN cho mô hình #1 và #2
        MiningRequestDto trainReq = new MiningRequestDto();
        trainReq.setDatasetId(ds.getId());
        trainReq.setPreprocessingRunId(pr1.getPreprocessingRunId());
        trainReq.setTransactionMethod("ADMISSION");
        trainReq.setSplitScope("TRAIN");
        trainReq.setMinSupport(0.20);
        trainReq.setMinConfidence(0.50);
        trainReq.setMinLift(1.0);
        trainReq.setMinSupportCount(2);
        trainReq.setMaxItemsetSize(3);

        MiningRun trainRun1 = miningService.executeMiningRun(miningService.createPendingRun("FP_GROWTH", trainReq, "admin").getId());
        evaluationService.evaluateRun(trainRun1.getId(), "VALIDATION", "admin");
        evaluationService.evaluateRun(trainRun1.getId(), "TEST", "admin");

        // Xác nhận TEST evaluation không xóa/ghi đè validationEvidenceStatus
        List<AssociationRuleEntity> evaluatedRules = associationRuleRepository.findByMiningRunIdWithItems(trainRun1.getId());
        assertFalse(evaluatedRules.isEmpty());
        for (AssociationRuleEntity rule : evaluatedRules) {
            assertNotEquals("PENDING_EVALUATION", rule.getValidationEvidenceStatus());
            assertNotEquals("PENDING_EVALUATION", rule.getTestEvidenceStatus());
        }

        ModelVersion mv1 = modelVersionService.createFromRun(trainRun1.getId(), "MV-ROLL-1-" + trainRun1.getId(), "M1", "admin");
        modelVersionService.approveModel(mv1.getId(), "Approve M1", "admin");
        mv1 = modelVersionService.activateModel(mv1.getId(), "Activate M1", "admin");
        assertTrue(mv1.getIsActive());

        MiningRun trainRun2 = miningService.executeMiningRun(miningService.createPendingRun("APRIORI", trainReq, "admin").getId());
        evaluationService.evaluateRun(trainRun2.getId(), "VALIDATION", "admin");
        evaluationService.evaluateRun(trainRun2.getId(), "TEST", "admin");
        ModelVersion mv2 = modelVersionService.createFromRun(trainRun2.getId(), "MV-ROLL-2-" + trainRun2.getId(), "M2", "admin");
        mv2 = modelVersionService.activateModel(mv2.getId(), "Activate M2", "admin");
        assertTrue(mv2.getIsActive());
        assertFalse(modelVersionRepository.findById(mv1.getId()).orElseThrow().getIsActive());

        // Rollback về mô hình #1
        ModelVersion rolledBack = modelVersionService.rollbackToPrevious("Revert test", "admin");
        assertEquals(mv1.getId(), rolledBack.getId());
        assertTrue(rolledBack.getIsActive());

        // Recommendation: báo lỗi thuốc chưa khớp & chặn DOCTOR gọi miningRunId trực tiếp
        RecommendationRequestDto recReq = new RecommendationRequestDto();
        recReq.setSelectedDrugs(List.of("ASPIRIN", "NON_EXISTENT_DRUG_XYZ"));
        RecommendationResponseDto resp = recommendationService.recommend(recReq, "admin", true);
        assertTrue(resp.getUnmappedDrugs().contains("NON_EXISTENT_DRUG_XYZ"));

        RecommendationRequestDto doctorDirectRun = new RecommendationRequestDto();
        doctorDirectRun.setSelectedDrugs(List.of("ASPIRIN"));
        doctorDirectRun.setMiningRunId(trainRun2.getId());
        assertThrows(AccessDeniedException.class,
                () -> recommendationService.recommend(doctorDirectRun, "doctor", false));

        // Security Web & REST checks: CSRF bắt buộc, DOCTOR bị chặn admin routes
        mockMvc.perform(post("/api/models/" + mv2.getId() + "/activate")
                        .with(user("doctor").roles("DOCTOR")).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/datasets/import")
                        .with(user("doctor").roles("DOCTOR")).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/recommendations")
                        .with(user("doctor").roles("DOCTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedDrugs\":[\"ASPIRIN\"]}"))
                .andExpect(status().isForbidden()); // thiếu CSRF token
        mockMvc.perform(post("/api/recommendations")
                        .with(user("doctor").roles("DOCTOR")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(Map.of("selectedDrugs", List.of("ASPIRIN"), "limit", 5))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/prescriptions/new").with(user("doctor").roles("DOCTOR")))
                .andExpect(status().isOk());
    }
}
