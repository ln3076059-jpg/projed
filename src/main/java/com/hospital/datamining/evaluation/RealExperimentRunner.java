package com.hospital.datamining.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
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
import java.util.*;

/**
 * Runner thực nghiệm khoa học trên dữ liệu thật MIMIC-III Clinical Database Demo v1.4.
 * Kích hoạt riêng qua profile 'experiment' để không chạy tự động khi khởi động web thông thường.
 */
@Component
@Profile("experiment")
public class RealExperimentRunner implements CommandLineRunner {

    private final DatasetRepository datasetRepository;
    private final DataPreprocessingService preprocessingService;
    private final DataAnalysisService analysisService;
    private final MiningService miningService;
    private final ModelEvaluationService evaluationService;
    private final ModelVersionService modelVersionService;
    private final ModelVersionRepository modelVersionRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final ConfigurableApplicationContext applicationContext;

    public RealExperimentRunner(
            DatasetRepository datasetRepository,
            DataPreprocessingService preprocessingService,
            DataAnalysisService analysisService,
            MiningService miningService,
            ModelEvaluationService evaluationService,
            ModelVersionService modelVersionService,
            ModelVersionRepository modelVersionRepository,
            EvaluationResultRepository evaluationResultRepository,
            ConfigurableApplicationContext applicationContext) {
        this.datasetRepository = datasetRepository;
        this.preprocessingService = preprocessingService;
        this.analysisService = analysisService;
        this.miningService = miningService;
        this.evaluationService = evaluationService;
        this.modelVersionService = modelVersionService;
        this.modelVersionRepository = modelVersionRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.applicationContext = applicationContext;
    }

    @Override
    public void run(String... args) throws Exception {
        Path rawCsv = Paths.get("datasets/raw/PRESCRIPTIONS.csv");
        if (!Files.exists(rawCsv)) {
            System.err.println("Missing dataset file: " + rawCsv.toAbsolutePath());
            return;
        }

        // 1. Nhập MIMIC-III Demo nếu chưa có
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

        // 2. Chạy tiền xử lý phương pháp TEMPORAL trước để ghi nhận so sánh, sau đó chốt ADMISSION
        DataQualityReport temporalReport = preprocessingService.preprocessAndBuildTransactions(
                dataset.getId(), "TEMPORAL", true, 42L, "admin");
        DataQualityReport admissionReport = preprocessingService.preprocessAndBuildTransactions(
                dataset.getId(), "ADMISSION", true, 42L, "admin");

        EdaReportDto eda = analysisService.analyzeDataset(dataset.getId(), "ADMISSION");
        Path resultsDir = Paths.get("experiments/results");
        Files.createDirectories(resultsDir);

        ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        mapper.writeValue(resultsDir.resolve("eda_summary.json").toFile(), eda);

        // 3. Khảo sát tham số trên tập TRAIN (Admission-based) cho cả Apriori & FP-Growth
        double[] minSupports = {0.25, 0.20, 0.15, 0.12};
        double[] minConfidences = {0.60, 0.70};
        double minLift = 1.2;

        List<Map<String, Object>> expRows = new ArrayList<>();
        MiningRun bestRun = null;
        double bestValF1At5 = -1.0;

        // Warm-up JVM
        MiningRequestDto warmup = new MiningRequestDto();
        warmup.setDatasetId(dataset.getId());
        warmup.setTransactionMethod("ADMISSION");
        warmup.setSplitScope("TRAIN");
        warmup.setMinSupport(0.25);
        warmup.setMinConfidence(0.70);
        warmup.setMinLift(1.2);
        warmup.setMinSupportCount(3);
        warmup.setMaxItemsetSize(3);
        miningService.executeMiningRun(miningService.createPendingRun("APRIORI", warmup, "admin").getId());
        miningService.executeMiningRun(miningService.createPendingRun("FP_GROWTH", warmup, "admin").getId());

        for (double sup : minSupports) {
            for (double conf : minConfidences) {
                for (String algo : List.of("APRIORI", "FP_GROWTH")) {
                    MiningRequestDto req = new MiningRequestDto();
                    req.setDatasetId(dataset.getId());
                    req.setTransactionMethod("ADMISSION");
                    req.setSplitScope("TRAIN");
                    req.setMinSupport(sup);
                    req.setMinConfidence(conf);
                    req.setMinLift(minLift);
                    req.setMinSupportCount(3);
                    req.setMaxItemsetSize(3);

                    MiningRun run = miningService.executeMiningRun(miningService.createPendingRun(algo, req, "admin").getId());
                    List<EvaluationResult> valEvals = evaluationService.evaluateRun(run.getId(), "VALIDATION", "admin");
                    EvaluationResult valAt5 = valEvals.stream().filter(e -> e.getKValue() == 5).findFirst().orElse(null);

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("runCode", run.getRunCode());
                    row.put("algorithm", run.getAlgorithmName());
                    row.put("method", run.getTransactionMethod());
                    row.put("minSupport", sup);
                    row.put("minConfidence", conf);
                    row.put("minLift", minLift);
                    row.put("totalTransactions", run.getTotalTransactions());
                    row.put("frequentItemsets", run.getFrequentItemsetCount());
                    row.put("rules", run.getRuleCount());
                    row.put("itemsetMiningMs", run.getItemsetMiningMs());
                    row.put("ruleGenMs", run.getRuleGenMs());
                    row.put("executionTimeMs", run.getExecutionTimeMs());
                    row.put("memoryBytes", run.getMemoryUsedBytes());
                    row.put("valPrecisionAt5", valAt5 != null ? valAt5.getPrecisionAtK() : 0.0);
                    row.put("valRecallAt5", valAt5 != null ? valAt5.getRecallAtK() : 0.0);
                    row.put("valHitRateAt5", valAt5 != null ? valAt5.getHitRateAtK() : 0.0);
                    row.put("valF1At5", valAt5 != null ? valAt5.getF1AtK() : 0.0);
                    row.put("valCoverage", valAt5 != null ? valAt5.getCoverage() : 0.0);
                    row.put("valRuleRetention", valAt5 != null ? valAt5.getRuleRetentionRate() : 0.0);
                    row.put("valMedianLift", valAt5 != null ? valAt5.getMedianLift() : 0.0);
                    row.put("baselinePopPrecAt5", valAt5 != null ? valAt5.getBaselinePopPrecision() : 0.0);
                    row.put("baselineCoocPrecAt5", valAt5 != null ? valAt5.getBaselineCoocPrecision() : 0.0);
                    expRows.add(row);

                    if (valAt5 != null && valAt5.getF1AtK() > bestValF1At5 && run.getRuleCount() >= 20) {
                        bestValF1At5 = valAt5.getF1AtK();
                        bestRun = run;
                    }
                }
            }
        }

        // Chạy thêm so sánh với phương pháp TEMPORAL trên bộ tham số tốt
        MiningRequestDto tempReq = new MiningRequestDto();
        tempReq.setDatasetId(dataset.getId());
        tempReq.setTransactionMethod("TEMPORAL");
        tempReq.setSplitScope("TRAIN");
        tempReq.setMinSupport(0.15);
        tempReq.setMinConfidence(0.60);
        tempReq.setMinLift(1.2);
        tempReq.setMinSupportCount(5);
        tempReq.setMaxItemsetSize(3);
        MiningRun tempFpRun = miningService.executeMiningRun(miningService.createPendingRun("FP_GROWTH", tempReq, "admin").getId());
        evaluationService.evaluateRun(tempFpRun.getId(), "VALIDATION", "admin");

        // 4. Đánh giá cuối cùng trên tập TEST cho mô hình tốt nhất dựa trên Validation & kích hoạt
        if (bestRun != null) {
            evaluationService.evaluateRun(bestRun.getId(), "TEST", "admin");
            String rationale = String.format(
                    "Lựa chọn %s (MinSupport=%.2f, MinConfidence=%.2f, MinLift=%.1f) do đạt Validation F1@5=%.4f cao nhất với %d luật kết hợp ổn định.",
                    bestRun.getAlgorithmName(), bestRun.getMinSupport(), bestRun.getMinConfidence(), bestRun.getMinLift(),
                    bestValF1At5, bestRun.getRuleCount());

            if (modelVersionRepository.findByIsActiveTrue().isEmpty()) {
                ModelVersion mv = modelVersionService.createFromRun(
                        bestRun.getId(), "v1.0-" + bestRun.getAlgorithmName() + "-MIMIC3-DEMO", rationale, "admin");
                modelVersionService.activateModel(mv.getId(), rationale, "admin");
            }
        }

        // 5. Xuất bảng kết quả thực nghiệm ra CSV & JSON
        mapper.writeValue(resultsDir.resolve("experiment_comparison.json").toFile(), expRows);
        try (BufferedWriter w = Files.newBufferedWriter(resultsDir.resolve("experiment_comparison.csv"), StandardCharsets.UTF_8);
             CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT.builder().setHeader(
                     "runCode", "algorithm", "method", "minSupport", "minConfidence", "minLift",
                     "totalTransactions", "frequentItemsets", "rules", "itemsetMiningMs", "ruleGenMs",
                     "executionTimeMs", "memoryBytes", "valPrecisionAt5", "valRecallAt5", "valHitRateAt5",
                     "valF1At5", "valCoverage", "valRuleRetention", "valMedianLift",
                     "baselinePopPrecAt5", "baselineCoocPrecAt5").build())) {
            for (Map<String, Object> r : expRows) {
                p.printRecord(r.values());
            }
        }

        System.out.println("EXPERIMENT_COMPLETED: datasetId=" + dataset.getId()
                + ", admissionValidRows=" + admissionReport.getValidRows()
                + ", temporalNotes=" + temporalReport.getSummaryNotes()
                + ", bestRun=" + (bestRun != null ? bestRun.getRunCode() : "NONE"));
        int exitCode = SpringApplication.exit(applicationContext, () -> 0);
        System.exit(exitCode);
    }
}
