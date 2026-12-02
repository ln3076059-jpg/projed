package com.hospital.datamining.analysis;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.dto.EdaReportDto;
import com.hospital.dto.NameCountDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Service
public class DataAnalysisService {

    private final DatasetRepository datasetRepository;
    private final DataQualityReportRepository dataQualityReportRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.storage.datasets-dir:datasets}")
    private String datasetsDir;

    public DataAnalysisService(
            DatasetRepository datasetRepository,
            DataQualityReportRepository dataQualityReportRepository,
            DrugMappingRepository drugMappingRepository,
            MiningTransactionRepository miningTransactionRepository) {
        this.datasetRepository = datasetRepository;
        this.dataQualityReportRepository = dataQualityReportRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.miningTransactionRepository = miningTransactionRepository;
    }

    @Transactional(readOnly = true)
    public EdaReportDto analyzeDataset(Long datasetId, String transactionMethod) {
        Dataset dataset = datasetRepository.findById(datasetId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dataset ID=" + datasetId));

        String method = "TEMPORAL".equalsIgnoreCase(transactionMethod) ? "TEMPORAL" : "ADMISSION";
        EdaReportDto dto = new EdaReportDto();
        dto.setDatasetId(datasetId);
        dto.setDatasetName(dataset.getName());

        Optional<DataQualityReport> dqrOpt = dataQualityReportRepository.findTopByDatasetIdOrderByCreatedAtDesc(datasetId);
        if (dqrOpt.isPresent()) {
            DataQualityReport dqr = dqrOpt.get();
            dto.setTotalRawRows(dqr.getTotalRawRows());
            dto.setValidCleanedRows(dqr.getValidRows());
            dto.setRemovedRows(dqr.getRemovedRows());
            dto.setDuplicateRows(dqr.getDuplicateRows());
            dto.setMissingDrugRows(dqr.getMissingDrugRows());
            dto.setMissingHadmRows(dqr.getMissingHadmRows());
            dto.setInvalidDateRows(dqr.getInvalidDateRows());
            dto.setUniquePatients(dqr.getUniquePatients());
            dto.setUniqueAdmissions(dqr.getUniqueAdmissions());
            dto.setUniqueRawDrugs(dqr.getUniqueRawDrugs());
            dto.setUniqueStdDrugs(dqr.getUniqueStdDrugs());
            dto.setNotes(dqr.getSummaryNotes());
            try {
                if (dqr.getMissingStatsJson() != null) {
                    dto.setMissingRatesPercent(objectMapper.readValue(dqr.getMissingStatsJson(), new TypeReference<>() {}));
                }
            } catch (Exception ignored) {
                dto.setMissingRatesPercent(Collections.emptyMap());
            }
        } else {
            dto.setTotalRawRows(dataset.getTotalRows());
            dto.setUniquePatients(dataset.getPatientCount());
            dto.setUniqueAdmissions(dataset.getAdmissionCount());
            dto.setUniqueRawDrugs(dataset.getDrugCount());
            dto.setMissingRatesPercent(Collections.emptyMap());
        }

        // Top 20 thuốc phổ biến
        List<DrugMapping> mappings = drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(datasetId);
        Map<String, String> codeToName = new HashMap<>();
        List<NameCountDto> topDrugs = new ArrayList<>();
        for (DrugMapping m : mappings) {
            codeToName.put(m.getDrugCode(), m.getCanonicalName());
            if (topDrugs.size() < 20) {
                topDrugs.add(new NameCountDto(m.getCanonicalName(), m.getOccurrenceCount()));
            }
        }
        dto.setTopDrugs(topDrugs);

        // Phân bố độ dài giao dịch & ma trận đồng xuất hiện Top 10 thuốc
        List<MiningTransaction> transactions = miningTransactionRepository.findWithItemsByDatasetAndMethod(datasetId, method);
        Map<String, Long> lengthBins = new LinkedHashMap<>();
        lengthBins.put("1-5 thuốc", 0L);
        lengthBins.put("6-10 thuốc", 0L);
        lengthBins.put("11-20 thuốc", 0L);
        lengthBins.put("21-35 thuốc", 0L);
        lengthBins.put("> 35 thuốc", 0L);

        List<String> topCodes = mappings.stream().limit(10).map(DrugMapping::getDrugCode).toList();
        List<String> heatmapLabels = topCodes.stream().map(c -> codeToName.getOrDefault(c, c)).toList();
        int n = topCodes.size();
        long[][] matrix = new long[n][n];
        Map<String, Integer> topIndex = new HashMap<>();
        for (int i = 0; i < n; i++) topIndex.put(topCodes.get(i), i);

        for (MiningTransaction tx : transactions) {
            int sz = tx.getItemCount();
            if (sz <= 5) lengthBins.merge("1-5 thuốc", 1L, Long::sum);
            else if (sz <= 10) lengthBins.merge("6-10 thuốc", 1L, Long::sum);
            else if (sz <= 20) lengthBins.merge("11-20 thuốc", 1L, Long::sum);
            else if (sz <= 35) lengthBins.merge("21-35 thuốc", 1L, Long::sum);
            else lengthBins.merge("> 35 thuốc", 1L, Long::sum);

            List<Integer> present = new ArrayList<>();
            for (MiningTransactionItem item : tx.getItems()) {
                Integer idx = topIndex.get(item.getDrugCode());
                if (idx != null) present.add(idx);
            }
            for (int a : present) {
                for (int b : present) {
                    matrix[a][b]++;
                }
            }
        }

        List<NameCountDto> txDist = new ArrayList<>();
        lengthBins.forEach((k, v) -> txDist.add(new NameCountDto(k, v)));
        dto.setTransactionLengthDist(txDist);
        dto.setHeatmapLabels(heatmapLabels);
        List<List<Long>> heatmapMatrix = new ArrayList<>();
        for (long[] row : matrix) {
            List<Long> r = new ArrayList<>(row.length);
            for (long val : row) r.add(val);
            heatmapMatrix.add(r);
        }
        dto.setHeatmapMatrix(heatmapMatrix);
        dto.setTopDiagnoses(loadTopDiagnosesIfPresent());

        return dto;
    }

    private List<NameCountDto> loadTopDiagnosesIfPresent() {
        Path diagPath = Paths.get(datasetsDir, "raw", "DIAGNOSES_ICD.csv");
        Path dictPath = Paths.get(datasetsDir, "raw", "D_ICD_DIAGNOSES.csv");
        if (!Files.exists(diagPath)) {
            return Collections.emptyList();
        }
        Map<String, String> icdNames = new HashMap<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader().setSkipHeaderRecord(true).setIgnoreHeaderCase(true).setTrim(true).build();
        if (Files.exists(dictPath)) {
            try (BufferedReader br = Files.newBufferedReader(dictPath, StandardCharsets.UTF_8);
                 CSVParser parser = new CSVParser(br, format)) {
                for (CSVRecord r : parser) {
                    String code = r.isMapped("icd9_code") ? r.get("icd9_code") : null;
                    String title = r.isMapped("short_title") ? r.get("short_title") : null;
                    if (code != null && title != null) {
                        icdNames.put(code.trim(), title.trim());
                    }
                }
            } catch (Exception ignored) {
            }
        }

        Map<String, Long> counts = new HashMap<>();
        try (BufferedReader br = Files.newBufferedReader(diagPath, StandardCharsets.UTF_8);
             CSVParser parser = new CSVParser(br, format)) {
            for (CSVRecord r : parser) {
                String code = r.isMapped("icd9_code") ? r.get("icd9_code") : null;
                if (code != null && !code.isBlank()) {
                    counts.merge(code.trim(), 1L, Long::sum);
                }
            }
        } catch (Exception ignored) {
            return Collections.emptyList();
        }

        return counts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(10)
                .map(e -> {
                    String label = icdNames.containsKey(e.getKey())
                            ? e.getKey() + " - " + icdNames.get(e.getKey())
                            : e.getKey();
                    return new NameCountDto(label, e.getValue());
                })
                .toList();
    }
}
