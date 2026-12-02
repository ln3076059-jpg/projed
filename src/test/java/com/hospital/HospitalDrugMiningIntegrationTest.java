package com.hospital;

import com.hospital.datamining.evaluation.ModelEvaluationService;
import com.hospital.datamining.model.MiningService;
import com.hospital.datamining.model.ModelVersionService;
import com.hospital.datamining.preprocessing.DataPreprocessingService;
import com.hospital.datamining.recommendation.RecommendationService;
import com.hospital.dto.MiningRequestDto;
import com.hospital.dto.RecommendationRequestDto;
import com.hospital.dto.RecommendationResponseDto;
import com.hospital.entity.*;
import com.hospital.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HospitalDrugMiningIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private DataPreprocessingService preprocessingService;
    @Autowired private MiningService miningService;
    @Autowired private ModelEvaluationService evaluationService;
    @Autowired private ModelVersionService modelVersionService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private DrugInteractionSignalRepository interactionSignalRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;

    @Test
    void testSecurityRolesAndEndToEndPipeline() throws Exception {
        // Kiểm tra phân quyền: chưa đăng nhập bị redirect /login hoặc 401
        mockMvc.perform(get("/api/datasets")).andExpect(status().isUnauthorized());
        // Doctor được phép tra cứu nhưng bị chặn audit-logs (chỉ ADMIN)
        mockMvc.perform(get("/audit-logs").with(user("doctor").roles("DOCTOR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/recommendations").with(user("doctor").roles("DOCTOR")))
                .andExpect(status().isOk());

        // Tạo dữ liệu test hợp lệ tạm trong target/
        Role adminRole = new Role();
        adminRole.setName("ROLE_ADMIN");
        adminRole = roleRepository.save(adminRole);

        User admin = new User();
        admin.setUsername("testadmin");
        admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
        admin.setFullName("Test Admin");
        admin.setRoles(Set.of(adminRole));
        userRepository.save(admin);

        DrugInteractionSignal sig = new DrugInteractionSignal();
        sig.setDrugAName("ASPIRIN");
        sig.setDrugBName("HEPARIN");
        sig.setAdverseEvent("Bleeding signal");
        sig.setSourceName("TWOSIDES");
        interactionSignalRepository.save(sig);

        Path csv = Files.createTempFile(Path.of("target"), "mimic_test_", ".csv");
        StringBuilder sb = new StringBuilder("row_id,subject_id,hadm_id,startdate,enddate,drug_type,drug,drug_name_generic,route\n");
        for (long p = 1; p <= 20; p++) {
            long hadm = 1000 + p;
            sb.append(p * 10 + 1).append(',').append(p).append(',').append(hadm).append(",2150-01-01 00:00:00,2150-01-03 00:00:00,MAIN,Aspirin,Aspirin,PO\n");
            sb.append(p * 10 + 2).append(',').append(p).append(',').append(hadm).append(",2150-01-01 00:00:00,2150-01-03 00:00:00,MAIN,Heparin,Heparin,IV\n");
            if (p % 2 == 0) {
                sb.append(p * 10 + 3).append(',').append(p).append(',').append(hadm).append(",2150-01-01 00:00:00,2150-01-02 00:00:00,MAIN,Metoprolol,Metoprolol,PO\n");
            }
        }
        Files.writeString(csv, sb.toString());

        Dataset ds = preprocessingService.importFromCsvFile(csv, "Test MIMIC", "PhysioNet", "v1", "test", "testadmin");
        DataQualityReport dqr = preprocessingService.preprocessAndBuildTransactions(ds.getId(), "ADMISSION", true, 42L, "testadmin");
        assertTrue(dqr.getValidRows() >= 50);

        MiningRequestDto req = new MiningRequestDto();
        req.setDatasetId(ds.getId());
        req.setTransactionMethod("ADMISSION");
        req.setSplitScope("TRAIN");
        req.setMinSupport(0.20);
        req.setMinConfidence(0.50);
        req.setMinLift(1.0);
        req.setMinSupportCount(2);
        req.setMaxItemsetSize(3);

        MiningRun apRun = miningService.executeMiningRun(miningService.createPendingRun("APRIORI", req, "testadmin").getId());
        MiningRun fpRun = miningService.executeMiningRun(miningService.createPendingRun("FP_GROWTH", req, "testadmin").getId());

        assertEquals("COMPLETED", apRun.getStatus());
        assertEquals("COMPLETED", fpRun.getStatus());
        assertEquals(apRun.getFrequentItemsetCount(), fpRun.getFrequentItemsetCount());
        assertEquals(apRun.getRuleCount(), fpRun.getRuleCount());

        List<EvaluationResult> valEvals = evaluationService.evaluateRun(fpRun.getId(), "VALIDATION", "testadmin");
        assertEquals(3, valEvals.size());

        ModelVersion mv = modelVersionService.createFromRun(fpRun.getId(), "TEST-MODEL-1", "Validated in test", "testadmin");
        // Chưa đánh giá TEST thì không thể kích hoạt (Gate lifecycle)
        assertThrows(com.hospital.exception.BusinessValidationException.class,
                () -> modelVersionService.activateModel(mv.getId(), "Premature activation", "testadmin"));

        List<EvaluationResult> testEvals = evaluationService.evaluateRun(fpRun.getId(), "TEST", "testadmin");
        assertEquals(3, testEvals.size());

        modelVersionService.approveModel(mv.getId(), "Approved in test", "testadmin");
        modelVersionService.activateModel(mv.getId(), "Activated in test", "testadmin");

        RecommendationRequestDto recReq = new RecommendationRequestDto();
        recReq.setSelectedDrugs(List.of("ASPIRIN"));
        RecommendationResponseDto resp = recommendationService.recommend(recReq, "testadmin");

        assertNotNull(resp);
        assertFalse(resp.getRecommendations().isEmpty());
        assertTrue(resp.getRecommendations().stream().anyMatch(r -> "HEPARIN".equals(r.getDrugName())));
        assertNotNull(resp.getClinicalDisclaimer());

        // Kiểm tra các trang danh sách SB Admin 2 (5 cột) và trang phụ thêm/sửa + CRUD
        mockMvc.perform(get("/").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/patients").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/patients/new").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/drugs/new").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/admissions/new").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/prescriptions/new").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/datasets/new").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
        mockMvc.perform(get("/models/new").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());

        mockMvc.perform(post("/patients/save").with(user("testadmin").roles("ADMIN")).with(csrf())
                .characterEncoding("UTF-8")
                .param("patientCode", "BN-TEST-99")
                .param("fullName", "Nguyễn Thị Ánh Tuyết")
                .param("gender", "Nữ")
                .param("address", "Khoa Tim mạch - Bệnh viện Bạch Mai"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patients"));

        String patientsHtml = mockMvc.perform(get("/patients").param("q", "Tuyết").with(user("testadmin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(patientsHtml.contains("Nguyễn Thị Ánh Tuyết"));
        assertTrue(patientsHtml.contains("Khoa Tim mạch - Bệnh viện Bạch Mai"));
    }
}
