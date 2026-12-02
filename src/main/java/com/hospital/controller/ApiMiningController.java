package com.hospital.controller;

import com.hospital.datamining.analysis.DataAnalysisService;
import com.hospital.datamining.evaluation.ModelEvaluationService;
import com.hospital.datamining.model.MiningService;
import com.hospital.datamining.model.ModelVersionService;
import com.hospital.datamining.preprocessing.DataPreprocessingService;
import com.hospital.datamining.recommendation.RecommendationService;
import com.hospital.dto.*;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiMiningController {

    private final DatasetRepository datasetRepository;
    private final DataPreprocessingService preprocessingService;
    private final DataAnalysisService analysisService;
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

    public ApiMiningController(
            DatasetRepository datasetRepository,
            DataPreprocessingService preprocessingService,
            DataAnalysisService analysisService,
            MiningTransactionRepository miningTransactionRepository,
            MiningService miningService,
            MiningRunRepository miningRunRepository,
            FrequentItemsetRepository frequentItemsetRepository,
            AssociationRuleRepository associationRuleRepository,
            ModelEvaluationService evaluationService,
            EvaluationResultRepository evaluationResultRepository,
            ModelVersionRepository modelVersionRepository,
            ModelVersionService modelVersionService,
            RecommendationService recommendationService) {
        this.datasetRepository = datasetRepository;
        this.preprocessingService = preprocessingService;
        this.analysisService = analysisService;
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
    }

    @PostMapping("/datasets/import")
    public ResponseEntity<Dataset> importDataset(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "sourceName", required = false) String sourceName,
            @RequestParam(value = "versionLabel", required = false) String versionLabel,
            @RequestParam(value = "description", required = false) String description,
            Authentication auth) throws IOException {
        Dataset saved = preprocessingService.importUploadedCsv(
                file, name, sourceName, versionLabel, description,
                auth != null ? auth.getName() : "admin");
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/datasets")
    public List<Dataset> listDatasets() {
        return datasetRepository.findAllByOrderByUploadedAtDesc();
    }

    @GetMapping("/datasets/{id}/statistics")
    public EdaReportDto datasetStatistics(
            @PathVariable Long id,
            @RequestParam(value = "method", defaultValue = "ADMISSION") String method) {
        return analysisService.analyzeDataset(id, method);
    }

    @PostMapping("/preprocessing/run")
    public DataQualityReport runPreprocessing(
            @RequestBody PreprocessingRequestDto req,
            Authentication auth) throws IOException {
        return preprocessingService.preprocessAndBuildTransactions(
                req.getDatasetId(),
                req.getTransactionMethod(),
                req.isExcludeBaseFluids(),
                req.getSeed(),
                auth != null ? auth.getName() : "admin");
    }

    @GetMapping("/transactions")
    public Page<Map<String, Object>> listTransactions(
            @RequestParam Long datasetId,
            @RequestParam(defaultValue = "ADMISSION") String method,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<MiningTransaction> txs = miningTransactionRepository.findByDatasetIdAndTransactionMethod(
                datasetId, method, PageRequest.of(page, Math.min(size, 100)));
        return txs.map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("transactionCode", t.getTransactionCode());
            m.put("subjectId", t.getSubjectId());
            m.put("hadmId", t.getHadmId());
            m.put("method", t.getTransactionMethod());
            m.put("splitSet", t.getSplitSet());
            m.put("itemCount", t.getItemCount());
            m.put("windowDate", t.getWindowDate());
            return m;
        });
    }

    @PostMapping("/mining/apriori")
    public ResponseEntity<MiningRun> runApriori(
            @Valid @RequestBody MiningRequestDto req,
            @RequestParam(defaultValue = "true") boolean async,
            Authentication auth) {
        String user = auth != null ? auth.getName() : "admin";
        MiningRun run = miningService.createPendingRun("APRIORI", req, user);
        if (async) {
            miningService.executeMiningJobAsync(run.getId());
            return ResponseEntity.accepted().body(run);
        }
        return ResponseEntity.ok(miningService.executeMiningRun(run.getId()));
    }

    @PostMapping("/mining/fpgrowth")
    public ResponseEntity<MiningRun> runFpGrowth(
            @Valid @RequestBody MiningRequestDto req,
            @RequestParam(defaultValue = "true") boolean async,
            Authentication auth) {
        String user = auth != null ? auth.getName() : "admin";
        MiningRun run = miningService.createPendingRun("FP_GROWTH", req, user);
        if (async) {
            miningService.executeMiningJobAsync(run.getId());
            return ResponseEntity.accepted().body(run);
        }
        return ResponseEntity.ok(miningService.executeMiningRun(run.getId()));
    }

    @GetMapping("/mining/runs")
    public List<MiningRun> listRuns() {
        return miningRunRepository.findAllByOrderByStartedAtDesc();
    }

    @GetMapping("/mining/runs/{id}")
    public MiningRun getRun(@PathVariable Long id) {
        return miningRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mining run ID=" + id));
    }

    @GetMapping("/mining/runs/{id}/itemsets")
    public Page<FrequentItemset> getRunItemsets(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return frequentItemsetRepository.findByMiningRunIdOrderByItemsetSizeAscSupportCountDesc(
                id, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/mining/runs/{id}/rules")
    public Page<AssociationRuleEntity> getRunRules(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return associationRuleRepository.findByMiningRunIdOrderByLiftDescConfidenceDesc(
                id, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/mining/runs/{id}/rules/export")
    public ResponseEntity<byte[]> exportRulesCsv(@PathVariable Long id) {
        List<AssociationRuleEntity> rules = associationRuleRepository.findByMiningRunIdOrderByLiftDescConfidenceDesc(id);
        StringBuilder sb = new StringBuilder();
        sb.append("Antecedent,Consequent,SupportCount,Support,Confidence,Lift,Leverage,Conviction,ValConfidence,ValLift,EvidenceStatus\n");
        for (AssociationRuleEntity r : rules) {
            sb.append('"').append(r.getAntecedentNames().replace("\"", "\"\"")).append("\",")
              .append('"').append(r.getConsequentNames().replace("\"", "\"\"")).append("\",")
              .append(r.getSupportCount()).append(',')
              .append(r.getSupport()).append(',')
              .append(r.getConfidence()).append(',')
              .append(r.getLift()).append(',')
              .append(r.getLeverage()).append(',')
              .append(r.getConviction()).append(',')
              .append(r.getValidationConfidence() != null ? r.getValidationConfidence() : "").append(',')
              .append(r.getValidationLift() != null ? r.getValidationLift() : "").append(',')
              .append(r.getEvidenceStatus()).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rules_run_" + id + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/evaluation/run")
    public List<EvaluationResult> runEvaluation(
            @RequestParam Long miningRunId,
            @RequestParam(defaultValue = "VALIDATION") String scope,
            Authentication auth) {
        return evaluationService.evaluateRun(miningRunId, scope, auth != null ? auth.getName() : "admin");
    }

    @GetMapping("/evaluation/compare")
    public Map<String, Object> compareAlgorithms() {
        List<MiningRun> completed = miningRunRepository.findByStatusOrderByStartedAtDesc("COMPLETED");
        List<EvaluationResult> evals = evaluationResultRepository.findAllByOrderByEvaluatedAtDesc();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("runs", completed);
        resp.put("evaluations", evals);
        return resp;
    }

    @PostMapping("/models/{id}/approve")
    public ModelVersion approveModel(
            @PathVariable Long id,
            @RequestParam(required = false) String rationale,
            Authentication auth) {
        return modelVersionService.approveModel(id, rationale, auth != null ? auth.getName() : "admin");
    }

    @PostMapping("/models/{id}/activate")
    public ModelVersion activateModel(
            @PathVariable Long id,
            @RequestParam(required = false) String rationale,
            Authentication auth) {
        return modelVersionService.activateModel(id, rationale, auth != null ? auth.getName() : "admin");
    }

    @PostMapping("/models/rollback")
    public ModelVersion rollbackModel(
            @RequestParam(required = false) String rationale,
            Authentication auth) {
        return modelVersionService.rollbackToPrevious(rationale, auth != null ? auth.getName() : "admin");
    }

    @GetMapping("/models/active")
    public ResponseEntity<ModelVersion> activeModel() {
        return modelVersionRepository.findByIsActiveTrue()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping("/recommendations")
    public RecommendationResponseDto recommend(
            @Valid @RequestBody RecommendationRequestDto request,
            Authentication auth) {
        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return recommendationService.recommend(request, auth != null ? auth.getName() : null, isAdmin);
    }
}
