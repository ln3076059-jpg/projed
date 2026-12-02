package com.hospital.controller;

import com.hospital.datamining.analysis.DataAnalysisService;
import com.hospital.datamining.evaluation.ModelEvaluationService;
import com.hospital.datamining.model.MiningService;
import com.hospital.datamining.model.ModelVersionService;
import com.hospital.datamining.preprocessing.DataPreprocessingService;
import com.hospital.datamining.recommendation.RecommendationService;
import com.hospital.dto.MiningRequestDto;
import com.hospital.dto.RecommendationRequestDto;
import com.hospital.dto.RecommendationResponseDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.hospital.service.AuditLogService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Paths;
import java.util.*;

@Controller
public class WebMiningController {

    private final DatasetRepository datasetRepository;
    private final DataPreprocessingService preprocessingService;
    private final DataAnalysisService analysisService;
    private final DataQualityReportRepository dataQualityReportRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final MiningService miningService;
    private final MiningRunRepository miningRunRepository;
    private final FrequentItemsetRepository frequentItemsetRepository;
    private final AssociationRuleRepository associationRuleRepository;
    private final ModelEvaluationService evaluationService;
    private final EvaluationResultRepository evaluationResultRepository;
    private final ModelVersionRepository modelVersionRepository;
    private final ModelVersionService modelVersionService;
    private final RecommendationService recommendationService;
    private final DrugRepository drugRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;

    public WebMiningController(
            DatasetRepository datasetRepository,
            DataPreprocessingService preprocessingService,
            DataAnalysisService analysisService,
            DataQualityReportRepository dataQualityReportRepository,
            DrugMappingRepository drugMappingRepository,
            MiningTransactionRepository miningTransactionRepository,
            MiningService miningService,
            MiningRunRepository miningRunRepository,
            FrequentItemsetRepository frequentItemsetRepository,
            AssociationRuleRepository associationRuleRepository,
            ModelEvaluationService evaluationService,
            EvaluationResultRepository evaluationResultRepository,
            ModelVersionRepository modelVersionRepository,
            ModelVersionService modelVersionService,
            RecommendationService recommendationService,
            DrugRepository drugRepository,
            AuditLogRepository auditLogRepository,
            AuditLogService auditLogService) {
        this.datasetRepository = datasetRepository;
        this.preprocessingService = preprocessingService;
        this.analysisService = analysisService;
        this.dataQualityReportRepository = dataQualityReportRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.miningTransactionRepository = miningTransactionRepository;
        this.miningService = miningService;
        this.miningRunRepository = miningRunRepository;
        this.frequentItemsetRepository = frequentItemsetRepository;
        this.associationRuleRepository = associationRuleRepository;
        this.evaluationService = evaluationService;
        this.evaluationResultRepository = evaluationResultRepository;
        this.modelVersionRepository = modelVersionRepository;
        this.modelVersionService = modelVersionService;
        this.recommendationService = recommendationService;
        this.drugRepository = drugRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditLogService = auditLogService;
    }

    // =========================================================================
    // DATASETS (Danh sách 5 cột + Tìm kiếm + Trang phụ Nhập/Thêm + Xóa)
    // =========================================================================
    @GetMapping("/datasets")
    public String datasets(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "datasets");
        model.addAttribute("q", q);
        model.addAttribute("datasets", datasetRepository.searchAll(q.trim()));
        return "mining/datasets";
    }

    @GetMapping("/datasets/new")
    public String newDatasetForm(Model model) {
        model.addAttribute("activePage", "datasets");
        return "mining/dataset_form";
    }

    @PostMapping("/datasets/upload")
    public String uploadDataset(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String sourceName,
            @RequestParam(required = false) String versionLabel,
            @RequestParam(required = false) String description,
            Authentication auth,
            RedirectAttributes ra) throws Exception {
        Dataset ds = preprocessingService.importUploadedCsv(file, name, sourceName, versionLabel, description, auth.getName());
        ra.addFlashAttribute("successMessage", "Đã nhập dataset '" + ds.getName() + "' (" + ds.getTotalRows() + " dòng).");
        return "redirect:/datasets";
    }

    @PostMapping("/datasets/import-mimic-demo")
    public String importLocalMimicDemo(Authentication auth, RedirectAttributes ra) throws Exception {
        Dataset ds = preprocessingService.importFromCsvFile(
                Paths.get("datasets/raw/PRESCRIPTIONS.csv"),
                "MIMIC-III Clinical Database Demo v1.4",
                "PhysioNet (Johnson et al., 2016)",
                "v1.4-demo",
                "Dữ liệu kê đơn bệnh nhân ICU công khai từ PhysioNet MIMIC-III Demo v1.4",
                auth.getName());
        ra.addFlashAttribute("successMessage", "Đã nhập MIMIC-III Demo (" + ds.getTotalRows() + " dòng).");
        return "redirect:/datasets";
    }

    @PostMapping("/datasets/{id}/delete")
    public String deleteDataset(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Dataset ds = datasetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dataset ID=" + id));
        String name = ds.getName();
        datasetRepository.delete(ds);
        auditLogService.log(auth.getName(), "DELETE_DATASET", "Dataset#" + id, name);
        ra.addFlashAttribute("successMessage", "Đã xóa dataset '" + name + "'.");
        return "redirect:/datasets";
    }

    // =========================================================================
    // EDA & TIỀN XỬ LÝ
    // =========================================================================
    @GetMapping("/eda")
    public String eda(
            @RequestParam(required = false) Long datasetId,
            @RequestParam(defaultValue = "ADMISSION") String method,
            Model model) {
        model.addAttribute("activePage", "eda");
        List<Dataset> datasets = datasetRepository.findAllByOrderByUploadedAtDesc();
        model.addAttribute("datasets", datasets);
        model.addAttribute("selectedMethod", method);
        Long targetId = datasetId != null ? datasetId : (datasets.isEmpty() ? null : datasets.get(0).getId());
        if (targetId != null) {
            model.addAttribute("selectedDatasetId", targetId);
            model.addAttribute("eda", analysisService.analyzeDataset(targetId, method));
        }
        return "mining/eda";
    }

    @GetMapping("/preprocessing")
    public String preprocessing(
            @RequestParam(required = false) Long datasetId,
            @RequestParam(defaultValue = "") String q,
            Model model) {
        model.addAttribute("activePage", "preprocessing");
        model.addAttribute("q", q);
        List<Dataset> datasets = datasetRepository.findAllByOrderByUploadedAtDesc();
        model.addAttribute("datasets", datasets);
        Long targetId = datasetId != null ? datasetId : (datasets.isEmpty() ? null : datasets.get(0).getId());
        if (targetId != null) {
            model.addAttribute("selectedDatasetId", targetId);
            dataQualityReportRepository.findTopByDatasetIdOrderByCreatedAtDesc(targetId)
                    .ifPresent(r -> model.addAttribute("qualityReport", r));
            model.addAttribute("drugMappings",
                    drugMappingRepository.searchByDataset(targetId, q.trim(), PageRequest.of(0, 50)).getContent());
        }
        return "mining/preprocessing";
    }

    @PostMapping("/preprocessing/run")
    public String runPreprocessing(
            @RequestParam Long datasetId,
            @RequestParam(defaultValue = "ADMISSION") String transactionMethod,
            @RequestParam(defaultValue = "true") boolean excludeBaseFluids,
            @RequestParam(defaultValue = "42") long seed,
            Authentication auth,
            RedirectAttributes ra) throws Exception {
        DataQualityReport report = preprocessingService.preprocessAndBuildTransactions(
                datasetId, transactionMethod, excludeBaseFluids, seed, auth.getName());
        ra.addFlashAttribute("successMessage",
                "Tiền xử lý hoàn tất: " + report.getValidRows() + " dòng hợp lệ, loại " + report.getRemovedRows()
                + " dòng, chuẩn hóa " + report.getUniqueStdDrugs() + " thuốc.");
        return "redirect:/preprocessing?datasetId=" + datasetId;
    }

    // =========================================================================
    // TẬP GIAO DỊCH (5 cột + tìm kiếm + chi tiết giao dịch)
    // =========================================================================
    @GetMapping("/transactions")
    public String transactions(
            @RequestParam(required = false) Long datasetId,
            @RequestParam(defaultValue = "ADMISSION") String method,
            @RequestParam(defaultValue = "") String splitSet,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("activePage", "transactions");
        List<Dataset> datasets = datasetRepository.findAllByOrderByUploadedAtDesc();
        model.addAttribute("datasets", datasets);
        model.addAttribute("selectedMethod", method);
        model.addAttribute("selectedSplit", splitSet);
        model.addAttribute("q", q);
        Long targetId = datasetId != null ? datasetId : (datasets.isEmpty() ? null : datasets.get(0).getId());
        if (targetId != null) {
            model.addAttribute("selectedDatasetId", targetId);
            model.addAttribute("txPage", miningTransactionRepository.searchTransactions(
                    targetId, method, splitSet.trim(), q.trim(), PageRequest.of(page, 25)));
            model.addAttribute("trainCount", miningTransactionRepository.countByDatasetIdAndTransactionMethodAndSplitSet(targetId, method, "TRAIN"));
            model.addAttribute("valCount", miningTransactionRepository.countByDatasetIdAndTransactionMethodAndSplitSet(targetId, method, "VALIDATION"));
            model.addAttribute("testCount", miningTransactionRepository.countByDatasetIdAndTransactionMethodAndSplitSet(targetId, method, "TEST"));
        }
        return "mining/transactions";
    }

    @GetMapping("/transactions/{id}")
    public String transactionDetail(@PathVariable Long id, Model model) {
        MiningTransaction tx = miningTransactionRepository.findByIdWithItems(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch ID=" + id));
        Map<String, String> codeToName = new HashMap<>();
        drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(tx.getDatasetId())
                .forEach(m -> codeToName.put(m.getDrugCode(), m.getCanonicalName()));
        model.addAttribute("activePage", "transactions");
        model.addAttribute("tx", tx);
        model.addAttribute("codeToName", codeToName);
        return "mining/transaction_detail";
    }

    // =========================================================================
    // KHAI PHÁ APRIORI & FP-GROWTH (5 cột + tìm kiếm + xóa lần chạy)
    // =========================================================================
    @GetMapping("/mining/apriori")
    public String aprioriPage(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "apriori");
        model.addAttribute("algorithm", "APRIORI");
        model.addAttribute("q", q);
        model.addAttribute("datasets", datasetRepository.findAllByOrderByUploadedAtDesc());
        String key = q.trim().toLowerCase();
        model.addAttribute("runs", miningRunRepository.findAllByOrderByStartedAtDesc().stream()
                .filter(r -> "APRIORI".equals(r.getAlgorithmName()))
                .filter(r -> key.isEmpty() || r.getRunCode().toLowerCase().contains(key) || r.getTransactionMethod().toLowerCase().contains(key))
                .toList());
        return "mining/run_mining";
    }

    @GetMapping("/mining/fpgrowth")
    public String fpGrowthPage(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "fpgrowth");
        model.addAttribute("algorithm", "FP_GROWTH");
        model.addAttribute("q", q);
        model.addAttribute("datasets", datasetRepository.findAllByOrderByUploadedAtDesc());
        String key = q.trim().toLowerCase();
        model.addAttribute("runs", miningRunRepository.findAllByOrderByStartedAtDesc().stream()
                .filter(r -> "FP_GROWTH".equals(r.getAlgorithmName()))
                .filter(r -> key.isEmpty() || r.getRunCode().toLowerCase().contains(key) || r.getTransactionMethod().toLowerCase().contains(key))
                .toList());
        return "mining/run_mining";
    }

    @PostMapping("/mining/execute")
    public String executeMiningWeb(
            @RequestParam String algorithm,
            @RequestParam Long datasetId,
            @RequestParam(defaultValue = "ADMISSION") String transactionMethod,
            @RequestParam(defaultValue = "TRAIN") String splitScope,
            @RequestParam(defaultValue = "0.20") double minSupport,
            @RequestParam(defaultValue = "0.60") double minConfidence,
            @RequestParam(defaultValue = "1.2") double minLift,
            @RequestParam(defaultValue = "3") int minSupportCount,
            @RequestParam(defaultValue = "3") int maxItemsetSize,
            Authentication auth,
            RedirectAttributes ra) {
        MiningRequestDto dto = new MiningRequestDto();
        dto.setDatasetId(datasetId);
        dto.setTransactionMethod(transactionMethod);
        dto.setSplitScope(splitScope);
        dto.setMinSupport(minSupport);
        dto.setMinConfidence(minConfidence);
        dto.setMinLift(minLift);
        dto.setMinSupportCount(minSupportCount);
        dto.setMaxItemsetSize(maxItemsetSize);

        MiningRun pending = miningService.createPendingRun(algorithm, dto, auth.getName());
        MiningRun done = miningService.executeMiningRun(pending.getId());
        if ("COMPLETED".equals(done.getStatus())) {
            ra.addFlashAttribute("successMessage",
                    "Chạy " + done.getAlgorithmName() + " hoàn tất (" + done.getExecutionTimeMs() + " ms): "
                    + done.getFrequentItemsetCount() + " tập phổ biến, " + done.getRuleCount() + " luật kết hợp.");
        } else {
            ra.addFlashAttribute("errorMessage", "Khai phá thất bại: " + done.getErrorMessage());
        }
        return "APRIORI".equals(done.getAlgorithmName()) ? "redirect:/mining/apriori" : "redirect:/mining/fpgrowth";
    }

    @PostMapping("/mining/runs/{id}/delete")
    public String deleteMiningRun(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        MiningRun run = miningRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lần chạy ID=" + id));
        String algo = run.getAlgorithmName();
        boolean usedByActiveModel = modelVersionRepository.findByIsActiveTrue()
                .map(m -> m.getMiningRunId().equals(id)).orElse(false);
        if (usedByActiveModel) {
            ra.addFlashAttribute("errorMessage", "Không thể xóa lần chạy đang được mô hình hoạt động sử dụng.");
        } else {
            miningRunRepository.delete(run);
            auditLogService.log(auth.getName(), "DELETE_MINING_RUN", "MiningRun#" + id, run.getRunCode());
            ra.addFlashAttribute("successMessage", "Đã xóa lần chạy " + run.getRunCode());
        }
        return "APRIORI".equals(algo) ? "redirect:/mining/apriori" : "redirect:/mining/fpgrowth";
    }

    // =========================================================================
    // LUẬT KẾT HỢP (5 cột + tìm kiếm)
    // =========================================================================
    @GetMapping("/rules")
    public String rulesPage(
            @RequestParam(required = false) Long runId,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("activePage", "rules");
        model.addAttribute("q", q);
        List<MiningRun> runs = miningRunRepository.findByStatusOrderByStartedAtDesc("COMPLETED");
        model.addAttribute("runs", runs);
        Long targetRunId = runId != null ? runId : (runs.isEmpty() ? null : runs.get(0).getId());
        if (targetRunId != null) {
            model.addAttribute("selectedRunId", targetRunId);
            miningRunRepository.findById(targetRunId).ifPresent(r -> model.addAttribute("selectedRun", r));
            model.addAttribute("rulesPage", associationRuleRepository.searchByRunId(
                    targetRunId, q.trim(), PageRequest.of(page, 25)));
        }
        return "mining/rules";
    }

    // =========================================================================
    // ĐÁNH GIÁ & SO SÁNH THUẬT TOÁN
    // =========================================================================
    @GetMapping("/evaluation")
    public String evaluationPage(@RequestParam(required = false) Long runId, Model model) {
        model.addAttribute("activePage", "evaluation");
        List<MiningRun> runs = miningRunRepository.findByStatusOrderByStartedAtDesc("COMPLETED");
        model.addAttribute("runs", runs);
        Long targetRunId = runId != null ? runId : (runs.isEmpty() ? null : runs.get(0).getId());
        if (targetRunId != null) {
            model.addAttribute("selectedRunId", targetRunId);
            miningRunRepository.findById(targetRunId).ifPresent(r -> model.addAttribute("selectedRun", r));
            model.addAttribute("evalResults", evaluationResultRepository.findByMiningRunIdOrderByEvalScopeAscKValueAsc(targetRunId));
        }
        return "mining/evaluation";
    }

    @PostMapping("/evaluation/run")
    public String runEvaluationWeb(
            @RequestParam Long miningRunId,
            @RequestParam(defaultValue = "VALIDATION") String scope,
            Authentication auth,
            RedirectAttributes ra) {
        List<EvaluationResult> res = evaluationService.evaluateRun(miningRunId, scope, auth.getName());
        ra.addFlashAttribute("successMessage", "Đã đánh giá mô hình trên tập " + scope + " (" + res.size() + " mức K).");
        return "redirect:/evaluation?runId=" + miningRunId;
    }

    @GetMapping("/compare")
    public String comparePage(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "ALL") String method,
            Model model) {
        model.addAttribute("activePage", "compare");
        model.addAttribute("q", q);
        model.addAttribute("method", method);
        String key = q.trim().toLowerCase();
        List<MiningRun> runs = miningRunRepository.findByStatusOrderByStartedAtDesc("COMPLETED").stream()
                .filter(r -> "ALL".equalsIgnoreCase(method) || method.equalsIgnoreCase(r.getTransactionMethod()))
                .filter(r -> key.isEmpty() || r.getRunCode().toLowerCase().contains(key) || r.getAlgorithmName().toLowerCase().contains(key))
                .toList();
        List<EvaluationResult> evals = evaluationResultRepository.findAllByOrderByEvaluatedAtDesc();

        Map<Long, EvaluationResult> valAt5ByRun = new HashMap<>();
        for (EvaluationResult er : evals) {
            if ("VALIDATION".equals(er.getEvalScope()) && er.getKValue() == 5) {
                valAt5ByRun.putIfAbsent(er.getMiningRunId(), er);
            }
        }
        model.addAttribute("runs", runs);
        model.addAttribute("valAt5ByRun", valAt5ByRun);
        return "mining/compare";
    }

    // =========================================================================
    // QUẢN LÝ MÔ HÌNH (Danh sách 5 cột + Tìm kiếm + Thêm/Sửa/Kích hoạt/Xóa)
    // =========================================================================
    @GetMapping("/models")
    public String modelsPage(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "models");
        model.addAttribute("q", q);
        model.addAttribute("models", modelVersionRepository.searchAll(q.trim()));
        return "mining/models";
    }

    @GetMapping("/models/new")
    public String newModelForm(Model model) {
        model.addAttribute("activePage", "models");
        model.addAttribute("modelVersion", new ModelVersion());
        model.addAttribute("runs", miningRunRepository.findByStatusOrderByStartedAtDesc("COMPLETED"));
        model.addAttribute("isEdit", false);
        return "mining/model_form";
    }

    @GetMapping("/models/{id}/edit")
    public String editModelForm(@PathVariable Long id, Model model) {
        ModelVersion mv = modelVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mô hình ID=" + id));
        model.addAttribute("activePage", "models");
        model.addAttribute("modelVersion", mv);
        model.addAttribute("runs", miningRunRepository.findByStatusOrderByStartedAtDesc("COMPLETED"));
        model.addAttribute("isEdit", true);
        return "mining/model_form";
    }

    @PostMapping({"/models/create", "/models/save"})
    public String saveModelWeb(
            @RequestParam(required = false) Long id,
            @RequestParam(required = false) Long miningRunId,
            @RequestParam(required = false) String versionCode,
            @RequestParam(required = false) String rationale,
            Authentication auth,
            RedirectAttributes ra) {
        if (id != null) {
            ModelVersion mv = modelVersionService.updateModelInfo(id, versionCode, rationale, auth.getName());
            ra.addFlashAttribute("successMessage", "Đã cập nhật thông tin mô hình " + mv.getVersionCode());
        } else {
            ModelVersion mv = modelVersionService.createFromRun(miningRunId, versionCode, rationale, auth.getName());
            ra.addFlashAttribute("successMessage", "Đã đóng gói phiên bản mô hình " + mv.getVersionCode());
        }
        return "redirect:/models";
    }

    @PostMapping("/models/{id}/approve")
    public String approveModelWeb(
            @PathVariable Long id,
            @RequestParam(required = false) String rationale,
            Authentication auth,
            RedirectAttributes ra) {
        try {
            ModelVersion mv = modelVersionService.approveModel(id, rationale, auth.getName());
            ra.addFlashAttribute("successMessage", "Đã phê duyệt mô hình " + mv.getVersionCode());
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/models";
    }

    @PostMapping("/models/{id}/activate")
    public String activateModelWeb(
            @PathVariable Long id,
            @RequestParam(required = false) String rationale,
            Authentication auth,
            RedirectAttributes ra) {
        try {
            ModelVersion mv = modelVersionService.activateModel(id, rationale, auth.getName());
            ra.addFlashAttribute("successMessage", "Đã kích hoạt mô hình " + mv.getVersionCode() + " cho chức năng phân tích tổ hợp thuốc.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/models";
    }

    @PostMapping("/models/rollback")
    public String rollbackModelWeb(
            @RequestParam(required = false) String rationale,
            Authentication auth,
            RedirectAttributes ra) {
        try {
            ModelVersion mv = modelVersionService.rollbackToPrevious(rationale, auth.getName());
            ra.addFlashAttribute("successMessage", "Đã rollback về mô hình " + mv.getVersionCode());
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/models";
    }

    @PostMapping("/models/{id}/delete")
    public String deleteModelWeb(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        try {
            modelVersionService.deleteModel(id, auth.getName());
            ra.addFlashAttribute("successMessage", "Đã xóa phiên bản mô hình.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/models";
    }

    // =========================================================================
    // PHÂN TÍCH TỔ HỢP THUỐC & NHẬT KÝ HỆ THỐNG
    // =========================================================================
    @GetMapping("/recommendations")
    public String recommendationsPage(Model model) {
        model.addAttribute("activePage", "recommendations");
        Optional<ModelVersion> active = modelVersionRepository.findByIsActiveTrue();
        model.addAttribute("activeModel", active.orElse(null));
        if (active.isPresent()) {
            model.addAttribute("availableDrugs",
                    drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(active.get().getDatasetId()));
        } else {
            model.addAttribute("availableDrugs", Collections.emptyList());
        }
        model.addAttribute("demoDrugs", drugRepository.findByActiveTrueOrderByDrugNameAsc());
        return "mining/recommendations";
    }

    @PostMapping("/recommendations/analyze")
    public String analyzeRecommendationWeb(
            @RequestParam List<String> selectedDrugs,
            Model model,
            Authentication auth) {
        model.addAttribute("activePage", "recommendations");
        Optional<ModelVersion> active = modelVersionRepository.findByIsActiveTrue();
        model.addAttribute("activeModel", active.orElse(null));
        if (active.isPresent()) {
            model.addAttribute("availableDrugs",
                    drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(active.get().getDatasetId()));
        } else {
            model.addAttribute("availableDrugs", Collections.emptyList());
        }
        model.addAttribute("demoDrugs", drugRepository.findByActiveTrueOrderByDrugNameAsc());
        model.addAttribute("selectedDrugsInput", selectedDrugs);

        try {
            RecommendationRequestDto req = new RecommendationRequestDto();
            req.setSelectedDrugs(selectedDrugs);
            req.setLimit(10);
            RecommendationResponseDto resp = recommendationService.recommend(req, auth.getName());
            model.addAttribute("result", resp);
        } catch (Exception ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        return "mining/recommendations";
    }

    @GetMapping("/audit-logs")
    public String auditLogs(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("activePage", "audit");
        model.addAttribute("q", q);
        model.addAttribute("logsPage", auditLogRepository.searchAll(q.trim(), PageRequest.of(page, 30)));
        return "mining/audit_logs";
    }
}
