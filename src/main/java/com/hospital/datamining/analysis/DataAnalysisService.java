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
    private final RawPrescriptionRepository rawPrescriptionRepository;
    private final CleanedPrescriptionRepository cleanedPrescriptionRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final VersionedDrugMappingRepository versionedDrugMappingRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.storage.datasets-dir:datasets}")
    private String datasetsDir;

    public DataAnalysisService(
            DatasetRepository datasetRepository,
            DataQualityReportRepository dataQualityReportRepository,
            RawPrescriptionRepository rawPrescriptionRepository,
            CleanedPrescriptionRepository cleanedPrescriptionRepository,
            DrugMappingRepository drugMappingRepository,
            VersionedDrugMappingRepository versionedDrugMappingRepository,
            MiningTransactionRepository miningTransactionRepository) {
        this.datasetRepository = datasetRepository;
        this.dataQualityReportRepository = dataQualityReportRepository;
        this.rawPrescriptionRepository = rawPrescriptionRepository;
        this.cleanedPrescriptionRepository = cleanedPrescriptionRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.versionedDrugMappingRepository = versionedDrugMappingRepository;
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

        Long activePrId = null;
        Optional<DataQualityReport> dqrOpt = dataQualityReportRepository.findTopByDatasetIdOrderByCreatedAtDesc(datasetId);
        if (dqrOpt.isPresent()) {
            DataQualityReport dqr = dqrOpt.get();
            activePrId = dqr.getPreprocessingRunId();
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
            dto.setDuplicateRatePercent(round2(dqr.getDuplicateRows() * 100.0 / Math.max(1L, dqr.getTotalRawRows())));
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

        // Top 20 thuốc phổ biến & tỷ lệ thuốc hiếm (ưu tiên mapping của lần tiền xử lý mới nhất)
        Map<String, String> codeToName = new HashMap<>();
        List<NameCountDto> topDrugs = new ArrayList<>();
        List<String> topCodes = new ArrayList<>();
        long rareCount = 0;
        long totalStdCount = 0;

        List<VersionedDrugMapping> vMappings = activePrId != null
                ? versionedDrugMappingRepository.findByPreprocessingRunIdOrderByOccurrenceCountDesc(activePrId)
                : Collections.emptyList();
        if (!vMappings.isEmpty()) {
            totalStdCount = vMappings.size();
            for (VersionedDrugMapping m : vMappings) {
                codeToName.put(m.getDrugCode(), m.getCanonicalName());
                if (m.getOccurrenceCount() <= 2) rareCount++;
                if (topDrugs.size() < 20) {
                    topDrugs.add(new NameCountDto(m.getCanonicalName(), m.getOccurrenceCount()));
                }
                if (topCodes.size() < 10) topCodes.add(m.getDrugCode());
            }
        } else {
            List<DrugMapping> mappings = drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(datasetId);
            totalStdCount = mappings.size();
            for (DrugMapping m : mappings) {
                codeToName.put(m.getDrugCode(), m.getCanonicalName());
                if (m.getOccurrenceCount() <= 2) rareCount++;
                if (topDrugs.size() < 20) {
                    topDrugs.add(new NameCountDto(m.getCanonicalName(), m.getOccurrenceCount()));
                }
                if (topCodes.size() < 10) topCodes.add(m.getDrugCode());
            }
        }
        dto.setTopDrugs(topDrugs);
        dto.setRareDrugCount(rareCount);
        dto.setRareDrugRatePercent(totalStdCount > 0 ? round2(rareCount * 100.0 / totalStdCount) : 0.0);

        // Trước & sau tiền xử lý
        Map<String, Object> beforeAfter = new LinkedHashMap<>();
        beforeAfter.put("rawRows", dto.getTotalRawRows());
        beforeAfter.put("validCleanedRows", dto.getValidCleanedRows());
        beforeAfter.put("removedRows", dto.getRemovedRows());
        beforeAfter.put("uniqueRawDrugs", dto.getUniqueRawDrugs());
        beforeAfter.put("uniqueStdDrugs", dto.getUniqueStdDrugs());
        double drugRedPct = dto.getUniqueRawDrugs() > 0
                ? round2((dto.getUniqueRawDrugs() - dto.getUniqueStdDrugs()) * 100.0 / dto.getUniqueRawDrugs()) : 0.0;
        beforeAfter.put("drugVariantReductionPercent", drugRedPct);
        dto.setBeforeAfterStats(beforeAfter);

        // Thống kê DRUG_TYPE, ROUTE từ dữ liệu kê đơn gốc
        List<RawPrescription> rawRows = rawPrescriptionRepository.findByDatasetId(datasetId);
        Map<String, Long> typeCounts = new HashMap<>();
        Map<String, Long> routeCounts = new HashMap<>();
        for (RawPrescription rp : rawRows) {
            String dt = rp.getDrugType() != null && !rp.getDrugType().isBlank() ? rp.getDrugType().trim().toUpperCase(Locale.ROOT) : "UNKNOWN";
            typeCounts.merge(dt, 1L, Long::sum);
            String rt = rp.getRoute() != null && !rp.getRoute().isBlank() ? rp.getRoute().trim().toUpperCase(Locale.ROOT) : "UNKNOWN";
            routeCounts.merge(rt, 1L, Long::sum);
        }
        dto.setDrugTypeDist(toSortedList(typeCounts, 10));
        dto.setRouteDist(toSortedList(routeCounts, 10));

        // Phân bố số thuốc theo bệnh nhân và đợt nhập viện
        List<CleanedPrescription> cleanedRows = cleanedPrescriptionRepository.findByDatasetIdAndIsValidTrue(datasetId);
        Map<Long, Set<String>> drugsByPatient = new HashMap<>();
        Map<Long, Set<String>> drugsByAdmission = new HashMap<>();
        for (CleanedPrescription cp : cleanedRows) {
            if (activePrId != null && cp.getPreprocessingRunId() != null && !activePrId.equals(cp.getPreprocessingRunId())) {
                continue;
            }
            if (cp.getSubjectId() != null && cp.getDrugCode() != null) {
                drugsByPatient.computeIfAbsent(cp.getSubjectId(), k -> new HashSet<>()).add(cp.getDrugCode());
            }
            if (cp.getHadmId() != null && cp.getDrugCode() != null) {
                drugsByAdmission.computeIfAbsent(cp.getHadmId(), k -> new HashSet<>()).add(cp.getDrugCode());
            }
        }
        dto.setDrugsPerPatientStats(computeDistributionSummary(drugsByPatient.values().stream().map(Set::size).toList()));
        dto.setDrugsPerAdmissionStats(computeDistributionSummary(drugsByAdmission.values().stream().map(Set::size).toList()));

        // Giao dịch của lần tiền xử lý hiện tại (tránh gộp nhiều preprocessing runs)
        List<MiningTransaction> transactions = activePrId != null
                ? miningTransactionRepository.findWithItemsByPreprocessingRunAndMethod(activePrId, method)
                : miningTransactionRepository.findWithItemsByDatasetAndMethod(datasetId, method);
        if (transactions.isEmpty() && activePrId != null) {
            transactions = miningTransactionRepository.findWithItemsByDatasetAndMethod(datasetId, method);
        }

        Map<String, Long> lengthBins = new LinkedHashMap<>();
        lengthBins.put("1-5 thuốc", 0L);
        lengthBins.put("6-10 thuốc", 0L);
        lengthBins.put("11-20 thuốc", 0L);
        lengthBins.put("21-35 thuốc", 0L);
        lengthBins.put("> 35 thuốc", 0L);

        List<String> heatmapLabels = topCodes.stream().map(c -> codeToName.getOrDefault(c, c)).toList();
        int n = topCodes.size();
        long[][] matrix = new long[n][n];
        Map<String, Integer> topIndex = new HashMap<>();
        for (int i = 0; i < n; i++) topIndex.put(topCodes.get(i), i);

        List<Integer> txLengths = new ArrayList<>(transactions.size());
        for (MiningTransaction tx : transactions) {
            int sz = tx.getItemCount();
            txLengths.add(sz);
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
        dto.setTxLengthStats(computeDistributionSummary(txLengths));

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

        // Dữ liệu bổ sung PATIENTS.csv, ADMISSIONS.csv, DIAGNOSES_ICD.csv, D_ICD_DIAGNOSES.csv
        dto.setPatientsInRawCohort(countCsvDataRows(Paths.get(datasetsDir, "raw", "PATIENTS.csv")));
        dto.setAdmissionsInRawCohort(countCsvDataRows(Paths.get(datasetsDir, "raw", "ADMISSIONS.csv")));
        dto.setTopDiagnoses(loadTopDiagnosesIfPresent());
        dto.setDrugByDiagnosisGroup(computeDrugsByDiagnosisChapter(drugsByAdmission));

        return dto;
    }

    private List<NameCountDto> computeDrugsByDiagnosisChapter(Map<Long, Set<String>> drugsByAdmission) {
        Path diagPath = Paths.get(datasetsDir, "raw", "DIAGNOSES_ICD.csv");
        if (!Files.exists(diagPath)) {
            return Collections.emptyList();
        }
        Map<String, Long> chapterRxCounts = new HashMap<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader().setSkipHeaderRecord(true).setIgnoreHeaderCase(true).setTrim(true).build();
        try (BufferedReader br = Files.newBufferedReader(diagPath, StandardCharsets.UTF_8);
             CSVParser parser = new CSVParser(br, format)) {
            for (CSVRecord r : parser) {
                String hadmStr = r.isMapped("hadm_id") ? r.get("hadm_id") : null;
                String icd = r.isMapped("icd9_code") ? r.get("icd9_code") : null;
                if (hadmStr == null || icd == null || icd.isBlank()) continue;
                try {
                    long hadmId = Long.parseLong(hadmStr.trim());
                    int drugCount = drugsByAdmission.getOrDefault(hadmId, Collections.emptySet()).size();
                    if (drugCount > 0) {
                        chapterRxCounts.merge(mapIcd9Chapter(icd.trim()), (long) drugCount, Long::sum);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
        return toSortedList(chapterRxCounts, 10);
    }

    private String mapIcd9Chapter(String code) {
        if (code.startsWith("V")) return "Yếu tố bổ sung (V-codes)";
        if (code.startsWith("E")) return "Nguyên nhân ngoại sinh (E-codes)";
        try {
            int prefix = Integer.parseInt(code.substring(0, Math.min(3, code.length())));
            if (prefix >= 390 && prefix <= 459) return "Hệ Tuần hoàn (390-459)";
            if (prefix >= 460 && prefix <= 519) return "Hệ Hô hấp (460-519)";
            if (prefix >= 1 && prefix <= 139) return "Nhiễm trùng & Ký sinh (001-139)";
            if (prefix >= 240 && prefix <= 279) return "Nội tiết & Chuyển hóa (240-279)";
            if (prefix >= 520 && prefix <= 579) return "Hệ Tiêu hóa (520-579)";
            if (prefix >= 580 && prefix <= 629) return "Hệ Tiết niệu (580-629)";
            if (prefix >= 800 && prefix <= 999) return "Chấn thương & Ngộ độc (800-999)";
            return "Nhóm ICD-9 khác";
        } catch (NumberFormatException e) {
            return "Nhóm ICD-9 khác";
        }
    }

    private long countCsvDataRows(Path path) {
        if (!Files.exists(path)) return 0L;
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build();
        try (BufferedReader br = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser parser = new CSVParser(br, format)) {
            long count = 0;
            for (CSVRecord ignored : parser) count++;
            return count;
        } catch (Exception e) {
            return 0L;
        }
    }

    private List<NameCountDto> toSortedList(Map<String, Long> map, int limit) {
        return map.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(e -> new NameCountDto(e.getKey(), e.getValue()))
                .toList();
    }

    private Map<String, Double> computeDistributionSummary(List<Integer> values) {
        Map<String, Double> stats = new LinkedHashMap<>();
        if (values == null || values.isEmpty()) {
            stats.put("count", 0.0);
            stats.put("min", 0.0);
            stats.put("median", 0.0);
            stats.put("mean", 0.0);
            stats.put("max", 0.0);
            stats.put("iqr", 0.0);
            return stats;
        }
        List<Integer> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int n = sorted.size();
        double sum = 0.0;
        for (int v : sorted) sum += v;
        double q1 = percentile(sorted, 25);
        double med = percentile(sorted, 50);
        double q3 = percentile(sorted, 75);
        stats.put("count", (double) n);
        stats.put("min", (double) sorted.get(0));
        stats.put("median", round2(med));
        stats.put("mean", round2(sum / n));
        stats.put("max", (double) sorted.get(n - 1));
        stats.put("iqr", round2(q3 - q1));
        return stats;
    }

    private double percentile(List<Integer> sorted, double pct) {
        if (sorted.isEmpty()) return 0.0;
        double pos = (pct / 100.0) * (sorted.size() - 1);
        int lo = (int) Math.floor(pos);
        int hi = (int) Math.ceil(pos);
        if (lo == hi) return sorted.get(lo);
        return sorted.get(lo) + (pos - lo) * (sorted.get(hi) - sorted.get(lo));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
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
