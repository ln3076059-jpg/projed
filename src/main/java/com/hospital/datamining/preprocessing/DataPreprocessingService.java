package com.hospital.datamining.preprocessing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.entity.*;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.hospital.service.AuditLogService;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class DataPreprocessingService {

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd")
    );

    private static final Set<String> PLACEHOLDERS = Set.of("", "NONE", "NULL", "N/A", "NA", "UNKNOWN", "UNDEFINED");

    private final DatasetRepository datasetRepository;
    private final RawPrescriptionRepository rawPrescriptionRepository;
    private final CleanedPrescriptionRepository cleanedPrescriptionRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final DataQualityReportRepository dataQualityReportRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.storage.datasets-dir:datasets}")
    private String datasetsDir;

    public DataPreprocessingService(
            DatasetRepository datasetRepository,
            RawPrescriptionRepository rawPrescriptionRepository,
            CleanedPrescriptionRepository cleanedPrescriptionRepository,
            DrugMappingRepository drugMappingRepository,
            DataQualityReportRepository dataQualityReportRepository,
            MiningTransactionRepository miningTransactionRepository,
            AuditLogService auditLogService) {
        this.datasetRepository = datasetRepository;
        this.rawPrescriptionRepository = rawPrescriptionRepository;
        this.cleanedPrescriptionRepository = cleanedPrescriptionRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.dataQualityReportRepository = dataQualityReportRepository;
        this.miningTransactionRepository = miningTransactionRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public Dataset importUploadedCsv(
            MultipartFile file,
            String name,
            String sourceName,
            String versionLabel,
            String description,
            String username) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("Tệp CSV tải lên không được để trống.");
        }
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "prescriptions.csv";
        if (!originalName.toLowerCase().endsWith(".csv")) {
            throw new BusinessValidationException("Chỉ hỗ trợ định dạng tệp .csv.");
        }
        Path rawDir = Paths.get(datasetsDir, "raw");
        Files.createDirectories(rawDir);
        Path targetPath = rawDir.resolve(System.currentTimeMillis() + "_" + Path.of(originalName).getFileName().toString());
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return importFromCsvFile(targetPath, name, sourceName, versionLabel, description, username);
    }

    @Transactional
    public Dataset importFromCsvFile(
            Path csvPath,
            String name,
            String sourceName,
            String versionLabel,
            String description,
            String username) throws IOException {
        if (!Files.exists(csvPath)) {
            throw new ResourceNotFoundException("Không tìm thấy tệp dữ liệu: " + csvPath);
        }

        Dataset dataset = new Dataset();
        dataset.setName(name != null && !name.isBlank() ? name.trim() : csvPath.getFileName().toString());
        dataset.setSourceName(sourceName != null && !sourceName.isBlank() ? sourceName.trim() : "PhysioNet MIMIC-III Clinical Database Demo v1.4");
        dataset.setVersionLabel(versionLabel != null && !versionLabel.isBlank() ? versionLabel.trim() : "v1.4-demo");
        dataset.setFileName(csvPath.getFileName().toString());
        dataset.setFilePath(csvPath.toString().replace("\\", "/"));
        dataset.setDescription(description);
        dataset.setUploadedBy(username);
        dataset.setStatus("IMPORTING");
        dataset = datasetRepository.save(dataset);

        List<RawPrescription> batch = new ArrayList<>(1000);
        long totalRows = 0;
        Set<Long> patients = new HashSet<>();
        Set<Long> admissions = new HashSet<>();
        Set<String> rawDrugs = new HashSet<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .build();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Files.newInputStream(csvPath), StandardCharsets.UTF_8));
             CSVParser parser = new CSVParser(reader, format)) {

            Map<String, Integer> headerMap = parser.getHeaderMap();
            if (!hasColumnIgnoreCase(headerMap, "subject_id")
                    || !hasColumnIgnoreCase(headerMap, "hadm_id")
                    || !hasColumnIgnoreCase(headerMap, "drug")) {
                throw new BusinessValidationException("Tệp CSV thiếu cột bắt buộc (subject_id, hadm_id, drug).");
            }

            for (CSVRecord record : parser) {
                RawPrescription raw = new RawPrescription();
                raw.setDatasetId(dataset.getId());
                raw.setMimicRowId(parseLongSafe(getCol(record, "row_id")));
                raw.setSubjectId(parseLongSafe(getCol(record, "subject_id")));
                raw.setHadmId(parseLongSafe(getCol(record, "hadm_id")));
                raw.setIcustayId(parseLongSafe(getCol(record, "icustay_id")));
                raw.setStartdate(trimToNull(getCol(record, "startdate"), 64));
                raw.setEnddate(trimToNull(getCol(record, "enddate"), 64));
                raw.setDrugType(trimToNull(getCol(record, "drug_type"), 64));
                raw.setDrug(trimToNull(getCol(record, "drug"), 255));
                raw.setDrugNameGeneric(trimToNull(getCol(record, "drug_name_generic"), 255));
                raw.setDrugNamePoe(trimToNull(getCol(record, "drug_name_poe"), 255));
                raw.setNdc(trimToNull(getCol(record, "ndc"), 64));
                raw.setGsn(trimToNull(getCol(record, "gsn"), 64));
                raw.setRoute(trimToNull(getCol(record, "route"), 64));
                raw.setDoseValRx(trimToNull(getCol(record, "dose_val_rx"), 64));
                raw.setDoseUnitRx(trimToNull(getCol(record, "dose_unit_rx"), 64));

                if (raw.getSubjectId() != null) patients.add(raw.getSubjectId());
                if (raw.getHadmId() != null) admissions.add(raw.getHadmId());
                if (raw.getDrug() != null) rawDrugs.add(raw.getDrug().toUpperCase(Locale.ROOT));

                batch.add(raw);
                totalRows++;
                if (batch.size() >= 1000) {
                    rawPrescriptionRepository.saveAll(batch);
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) {
                rawPrescriptionRepository.saveAll(batch);
            }
        }

        dataset.setTotalRows(totalRows);
        dataset.setPatientCount((long) patients.size());
        dataset.setAdmissionCount((long) admissions.size());
        dataset.setDrugCount((long) rawDrugs.size());
        dataset.setStatus("IMPORTED");
        dataset = datasetRepository.save(dataset);

        auditLogService.log(username, "IMPORT_DATASET", "Dataset#" + dataset.getId(),
                "Imported " + totalRows + " rows from " + dataset.getFileName());
        return dataset;
    }

    @Transactional
    public DataQualityReport preprocessAndBuildTransactions(
            Long datasetId,
            String transactionMethod,
            boolean excludeBaseFluids,
            long seed,
            String username) throws IOException {
        Dataset dataset = datasetRepository.findById(datasetId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dataset ID=" + datasetId));

        String method = "TEMPORAL".equalsIgnoreCase(transactionMethod) ? "TEMPORAL" : "ADMISSION";
        List<RawPrescription> rawRows = rawPrescriptionRepository.findByDatasetId(datasetId);
        if (rawRows.isEmpty()) {
            throw new BusinessValidationException("Dataset chưa có dữ liệu gốc để tiền xử lý.");
        }

        // Xóa dữ liệu tiền xử lý cũ của dataset để chạy tái lập sạch sẽ
        cleanedPrescriptionRepository.deleteByDatasetId(datasetId);
        dataQualityReportRepository.deleteByDatasetId(datasetId);
        miningTransactionRepository.deleteByDatasetIdAndTransactionMethod(datasetId, method);
        drugMappingRepository.deleteByDatasetId(datasetId);
        drugMappingRepository.flush();

        long duplicateRows = 0;
        long missingDrugRows = 0;
        long missingHadmRows = 0;
        long invalidDateRows = 0;
        long baseFluidRows = 0;
        long validRows = 0;
        long removedRows = 0;

        long missingStartDateCount = 0;
        long missingEndDateCount = 0;
        long missingGenericCount = 0;
        long missingRouteCount = 0;
        long missingNdcCount = 0;

        Set<Long> uniquePatients = new HashSet<>();
        Set<Long> uniqueAdmissions = new HashSet<>();
        Set<String> uniqueRawDrugs = new HashSet<>();
        Map<String, Long> canonicalCounts = new HashMap<>();
        Map<String, Set<String>> canonicalVariants = new HashMap<>();
        Set<String> dedupKeys = new HashSet<>();

        List<CleanedPrescription> cleanedList = new ArrayList<>(rawRows.size());
        List<CleanedPrescription> validCleaned = new ArrayList<>();

        for (RawPrescription raw : rawRows) {
            if (raw.getStartdate() == null) missingStartDateCount++;
            if (raw.getEnddate() == null) missingEndDateCount++;
            if (raw.getDrugNameGeneric() == null) missingGenericCount++;
            if (raw.getRoute() == null) missingRouteCount++;
            if (raw.getNdc() == null) missingNdcCount++;
            if (raw.getDrug() != null) uniqueRawDrugs.add(raw.getDrug().trim().toUpperCase(Locale.ROOT));

            CleanedPrescription cleaned = new CleanedPrescription();
            cleaned.setDatasetId(datasetId);
            cleaned.setRawId(raw.getId());
            cleaned.setSubjectId(raw.getSubjectId());
            cleaned.setHadmId(raw.getHadmId());
            cleaned.setRoute(normalizeText(raw.getRoute()));

            LocalDateTime start = parseDateTimeSafe(raw.getStartdate());
            LocalDateTime end = parseDateTimeSafe(raw.getEnddate());
            cleaned.setStartdate(start);
            cleaned.setEnddate(end);

            String rawDrugNorm = normalizeDrugName(raw.getDrug());
            String genericNorm = normalizeDrugName(raw.getDrugNameGeneric());
            String chosenCanonical = !isPlaceholder(genericNorm) ? genericNorm : rawDrugNorm;
            cleaned.setDrugNormalized(truncate(rawDrugNorm, 191));
            cleaned.setDrugGenericStd(truncate(chosenCanonical, 191));

            String reason = null;
            if (raw.getSubjectId() == null || raw.getHadmId() == null) {
                reason = "MISSING_HADM_OR_SUBJECT";
                missingHadmRows++;
            } else if (isPlaceholder(chosenCanonical)) {
                reason = "MISSING_DRUG_NAME";
                missingDrugRows++;
            } else if (excludeBaseFluids && "BASE".equalsIgnoreCase(raw.getDrugType())) {
                reason = "IV_BASE_CARRIER_FLUID";
                baseFluidRows++;
            } else if (start != null && end != null && end.isBefore(start)) {
                reason = "INVALID_DATE_RANGE";
                invalidDateRows++;
            } else {
                String dedupKey = raw.getHadmId() + "|" + (start != null ? start.toLocalDate() : "NO_START")
                        + "|" + (end != null ? end.toLocalDate() : "NO_END")
                        + "|" + chosenCanonical + "|" + (cleaned.getRoute() != null ? cleaned.getRoute() : "");
                if (!dedupKeys.add(dedupKey)) {
                    reason = "DUPLICATE_RECORD";
                    duplicateRows++;
                }
            }

            if (reason != null) {
                cleaned.setIsValid(false);
                cleaned.setRemovalReason(reason);
                removedRows++;
            } else {
                cleaned.setIsValid(true);
                validRows++;
                uniquePatients.add(raw.getSubjectId());
                uniqueAdmissions.add(raw.getHadmId());
                canonicalCounts.merge(chosenCanonical, 1L, Long::sum);
                if (raw.getDrug() != null) {
                    canonicalVariants.computeIfAbsent(chosenCanonical, k -> new TreeSet<>()).add(raw.getDrug().trim());
                }
                validCleaned.add(cleaned);
            }
            cleanedList.add(cleaned);
        }

        // Gán mã thuốc duy nhất (D0001, D0002...) theo tần suất giảm dần rồi thứ tự từ điển
        List<Map.Entry<String, Long>> sortedDrugs = new ArrayList<>(canonicalCounts.entrySet());
        sortedDrugs.sort((a, b) -> {
            int cmp = Long.compare(b.getValue(), a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
        });

        Map<String, DrugMapping> mappingByName = new HashMap<>();
        List<DrugMapping> mappingsToSave = new ArrayList<>(sortedDrugs.size());
        int codeIndex = 1;
        for (Map.Entry<String, Long> entry : sortedDrugs) {
            String drugCode = String.format("D%04d", codeIndex++);
            DrugMapping mapping = new DrugMapping();
            mapping.setDatasetId(datasetId);
            mapping.setDrugCode(drugCode);
            mapping.setCanonicalName(truncate(entry.getKey(), 191));
            Set<String> variants = canonicalVariants.getOrDefault(entry.getKey(), Collections.emptySet());
            mapping.setOriginalVariants(String.join("; ", variants));
            mapping.setOccurrenceCount(entry.getValue());
            mappingsToSave.add(mapping);
            mappingByName.put(entry.getKey(), mapping);
        }
        mappingsToSave = drugMappingRepository.saveAll(mappingsToSave);
        mappingByName.clear();
        for (DrugMapping m : mappingsToSave) {
            mappingByName.put(m.getCanonicalName(), m);
        }

        for (CleanedPrescription cp : validCleaned) {
            DrugMapping m = mappingByName.get(cp.getDrugGenericStd());
            if (m != null) {
                cp.setDrugCode(m.getDrugCode());
            }
        }
        saveCleanedInBatches(cleanedList);

        // Chia dữ liệu theo SUBJECT_ID: 70% TRAIN, 15% VALIDATION, 15% TEST với seed cố định
        Map<Long, String> patientSplits = splitPatientsBySeed(uniquePatients, seed);

        // Tạo tập giao dịch theo phương pháp được chọn
        List<MiningTransaction> transactions = buildTransactions(datasetId, validCleaned, mappingByName, patientSplits, method);
        saveTransactionsInBatches(transactions);

        // Xuất tệp phục vụ kiểm chứng và tái lập (Bước 11)
        exportArtifacts(datasetId, rawRows.size(), validRows, removedRows, duplicateRows, missingDrugRows,
                missingHadmRows, invalidDateRows, baseFluidRows, mappingsToSave, validCleaned, transactions);

        // Lưu báo cáo chất lượng dữ liệu
        Map<String, Double> missingRates = new LinkedHashMap<>();
        double totalD = Math.max(1, rawRows.size());
        missingRates.put("drug", round2(missingDrugRows * 100.0 / totalD));
        missingRates.put("drug_name_generic", round2(missingGenericCount * 100.0 / totalD));
        missingRates.put("startdate", round2(missingStartDateCount * 100.0 / totalD));
        missingRates.put("enddate", round2(missingEndDateCount * 100.0 / totalD));
        missingRates.put("route", round2(missingRouteCount * 100.0 / totalD));
        missingRates.put("ndc", round2(missingNdcCount * 100.0 / totalD));

        DataQualityReport report = new DataQualityReport();
        report.setDatasetId(datasetId);
        report.setTotalRawRows((long) rawRows.size());
        report.setValidRows(validRows);
        report.setRemovedRows(removedRows);
        report.setDuplicateRows(duplicateRows);
        report.setMissingDrugRows(missingDrugRows);
        report.setMissingHadmRows(missingHadmRows);
        report.setInvalidDateRows(invalidDateRows);
        report.setUniquePatients((long) uniquePatients.size());
        report.setUniqueAdmissions((long) uniqueAdmissions.size());
        report.setUniqueRawDrugs((long) uniqueRawDrugs.size());
        report.setUniqueStdDrugs((long) mappingsToSave.size());
        report.setMissingStatsJson(objectMapper.writeValueAsString(missingRates));
        report.setSummaryNotes(String.format(
                "Phương pháp giao dịch: %s | Loại bỏ dung môi BASE: %s (%d dòng) | Seed chia tập: %d | Tổng giao dịch: %d",
                method, excludeBaseFluids, baseFluidRows, seed, transactions.size()));
        report = dataQualityReportRepository.save(report);

        dataset.setStatus("PREPROCESSED");
        dataset.setDrugCount((long) mappingsToSave.size());
        datasetRepository.save(dataset);

        auditLogService.log(username, "PREPROCESS_DATASET", "Dataset#" + datasetId,
                "Valid=" + validRows + ", Removed=" + removedRows + ", Method=" + method + ", Transactions=" + transactions.size());
        return report;
    }

    private Map<Long, String> splitPatientsBySeed(Set<Long> uniquePatients, long seed) {
        List<Long> sortedIds = new ArrayList<>(uniquePatients);
        Collections.sort(sortedIds);
        Collections.shuffle(sortedIds, new Random(seed));
        int n = sortedIds.size();
        int trainEnd = (int) Math.round(n * 0.70);
        int valEnd = trainEnd + (int) Math.round(n * 0.15);
        Map<Long, String> splits = new HashMap<>();
        for (int i = 0; i < n; i++) {
            String split;
            if (i < trainEnd) {
                split = "TRAIN";
            } else if (i < valEnd) {
                split = "VALIDATION";
            } else {
                split = "TEST";
            }
            splits.put(sortedIds.get(i), split);
        }
        return splits;
    }

    private List<MiningTransaction> buildTransactions(
            Long datasetId,
            List<CleanedPrescription> validCleaned,
            Map<String, DrugMapping> mappingByName,
            Map<Long, String> patientSplits,
            String method) {

        List<MiningTransaction> result = new ArrayList<>();
        if ("ADMISSION".equals(method)) {
            Map<Long, List<CleanedPrescription>> byHadm = new TreeMap<>();
            for (CleanedPrescription cp : validCleaned) {
                byHadm.computeIfAbsent(cp.getHadmId(), k -> new ArrayList<>()).add(cp);
            }
            for (Map.Entry<Long, List<CleanedPrescription>> entry : byHadm.entrySet()) {
                Long hadmId = entry.getKey();
                Long subjectId = entry.getValue().get(0).getSubjectId();
                String split = patientSplits.getOrDefault(subjectId, "TRAIN");

                Set<String> uniqueCodes = new TreeSet<>();
                for (CleanedPrescription cp : entry.getValue()) {
                    if (cp.getDrugCode() != null) {
                        uniqueCodes.add(cp.getDrugCode());
                    }
                }
                if (uniqueCodes.isEmpty()) continue;

                MiningTransaction tx = new MiningTransaction();
                tx.setDatasetId(datasetId);
                tx.setTransactionCode("ADM-" + hadmId);
                tx.setSubjectId(subjectId);
                tx.setHadmId(hadmId);
                tx.setTransactionMethod("ADMISSION");
                tx.setSplitSet(split);
                tx.setItemCount(uniqueCodes.size());
                for (String code : uniqueCodes) {
                    MiningTransactionItem item = new MiningTransactionItem();
                    item.setTransaction(tx);
                    item.setDrugCode(code);
                    DrugMapping dm = findMappingByCode(mappingByName.values(), code);
                    if (dm != null) item.setDrugMappingId(dm.getId());
                    tx.getItems().add(item);
                }
                result.add(tx);
            }
        } else {
            // TEMPORAL: Nhóm theo (HADM_ID, ngày hiệu lực) từ STARTDATE đến ENDDATE (giới hạn tối đa 30 ngày/đơn)
            Map<String, Set<String>> bucketDrugs = new TreeMap<>();
            Map<String, Long> bucketSubject = new HashMap<>();
            Map<String, Long> bucketHadm = new HashMap<>();
            Map<String, LocalDate> bucketDate = new HashMap<>();

            for (CleanedPrescription cp : validCleaned) {
                if (cp.getStartdate() == null || cp.getDrugCode() == null) continue;
                LocalDate start = cp.getStartdate().toLocalDate();
                LocalDate end = cp.getEnddate() != null ? cp.getEnddate().toLocalDate() : start;
                if (end.isBefore(start)) continue;
                LocalDate cappedEnd = end.isAfter(start.plusDays(30)) ? start.plusDays(30) : end;

                for (LocalDate d = start; !d.isAfter(cappedEnd); d = d.plusDays(1)) {
                    String key = cp.getHadmId() + "_" + d;
                    bucketDrugs.computeIfAbsent(key, k -> new TreeSet<>()).add(cp.getDrugCode());
                    bucketSubject.put(key, cp.getSubjectId());
                    bucketHadm.put(key, cp.getHadmId());
                    bucketDate.put(key, d);
                }
            }

            for (Map.Entry<String, Set<String>> entry : bucketDrugs.entrySet()) {
                String key = entry.getKey();
                Set<String> codes = entry.getValue();
                if (codes.isEmpty()) continue;
                Long subjectId = bucketSubject.get(key);
                MiningTransaction tx = new MiningTransaction();
                tx.setDatasetId(datasetId);
                tx.setTransactionCode("TMP-" + key);
                tx.setSubjectId(subjectId);
                tx.setHadmId(bucketHadm.get(key));
                tx.setTransactionMethod("TEMPORAL");
                tx.setSplitSet(patientSplits.getOrDefault(subjectId, "TRAIN"));
                tx.setItemCount(codes.size());
                tx.setWindowDate(bucketDate.get(key));
                for (String code : codes) {
                    MiningTransactionItem item = new MiningTransactionItem();
                    item.setTransaction(tx);
                    item.setDrugCode(code);
                    DrugMapping dm = findMappingByCode(mappingByName.values(), code);
                    if (dm != null) item.setDrugMappingId(dm.getId());
                    tx.getItems().add(item);
                }
                result.add(tx);
            }
        }
        return result;
    }

    private DrugMapping findMappingByCode(Collection<DrugMapping> mappings, String code) {
        for (DrugMapping dm : mappings) {
            if (code.equals(dm.getDrugCode())) {
                return dm;
            }
        }
        return null;
    }

    private void exportArtifacts(
            Long datasetId,
            long totalRaw,
            long validRows,
            long removedRows,
            long duplicateRows,
            long missingDrugRows,
            long missingHadmRows,
            long invalidDateRows,
            long baseFluidRows,
            List<DrugMapping> mappings,
            List<CleanedPrescription> validCleaned,
            List<MiningTransaction> transactions) throws IOException {
        Path processedDir = Paths.get(datasetsDir, "processed");
        Path txDir = Paths.get(datasetsDir, "transactions");
        Files.createDirectories(processedDir);
        Files.createDirectories(txDir);

        // 1. drug_mapping.csv
        try (BufferedWriter writer = Files.newBufferedWriter(processedDir.resolve("drug_mapping.csv"), StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("dataset_id", "drug_code", "canonical_name", "occurrence_count", "original_variants").build())) {
            for (DrugMapping m : mappings) {
                printer.printRecord(datasetId, m.getDrugCode(), m.getCanonicalName(), m.getOccurrenceCount(), m.getOriginalVariants());
            }
        }

        // 2. cleaned_prescriptions.csv
        try (BufferedWriter writer = Files.newBufferedWriter(processedDir.resolve("cleaned_prescriptions.csv"), StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("subject_id", "hadm_id", "drug_code", "drug_generic_std", "route", "startdate", "enddate").build())) {
            for (CleanedPrescription cp : validCleaned) {
                printer.printRecord(cp.getSubjectId(), cp.getHadmId(), cp.getDrugCode(), cp.getDrugGenericStd(),
                        cp.getRoute(), cp.getStartdate(), cp.getEnddate());
            }
        }

        // 3. preprocessing_summary.csv
        try (BufferedWriter writer = Files.newBufferedWriter(processedDir.resolve("preprocessing_summary.csv"), StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("metric", "value").build())) {
            printer.printRecord("dataset_id", datasetId);
            printer.printRecord("total_raw_rows", totalRaw);
            printer.printRecord("valid_rows", validRows);
            printer.printRecord("removed_rows", removedRows);
            printer.printRecord("duplicate_rows", duplicateRows);
            printer.printRecord("missing_drug_rows", missingDrugRows);
            printer.printRecord("missing_hadm_rows", missingHadmRows);
            printer.printRecord("invalid_date_rows", invalidDateRows);
            printer.printRecord("iv_base_carrier_fluid_rows", baseFluidRows);
            printer.printRecord("unique_standardized_drugs", mappings.size());
            printer.printRecord("total_transactions", transactions.size());
        }

        // 4. transactions.csv & transactions.txt
        try (BufferedWriter csvW = Files.newBufferedWriter(txDir.resolve("transactions.csv"), StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(csvW, CSVFormat.DEFAULT.builder()
                     .setHeader("transaction_code", "subject_id", "hadm_id", "method", "split_set", "item_count", "items").build());
             BufferedWriter txtW = Files.newBufferedWriter(txDir.resolve("transactions.txt"), StandardCharsets.UTF_8)) {
            for (MiningTransaction tx : transactions) {
                List<String> codes = tx.getItems().stream().map(MiningTransactionItem::getDrugCode).sorted().toList();
                printer.printRecord(tx.getTransactionCode(), tx.getSubjectId(), tx.getHadmId(),
                        tx.getTransactionMethod(), tx.getSplitSet(), tx.getItemCount(), String.join(" ", codes));
                txtW.write(String.join(" ", codes));
                txtW.newLine();
            }
        }
    }

    private void saveCleanedInBatches(List<CleanedPrescription> list) {
        int batchSize = 1000;
        for (int i = 0; i < list.size(); i += batchSize) {
            cleanedPrescriptionRepository.saveAll(list.subList(i, Math.min(i + batchSize, list.size())));
        }
    }

    private void saveTransactionsInBatches(List<MiningTransaction> list) {
        int batchSize = 200;
        for (int i = 0; i < list.size(); i += batchSize) {
            miningTransactionRepository.saveAll(list.subList(i, Math.min(i + batchSize, list.size())));
        }
    }

    private boolean hasColumnIgnoreCase(Map<String, Integer> headerMap, String target) {
        for (String key : headerMap.keySet()) {
            if (target.equalsIgnoreCase(key)) {
                return true;
            }
        }
        return false;
    }

    private String getCol(CSVRecord record, String name) {
        try {
            if (record.isMapped(name)) {
                return record.get(name);
            }
        } catch (IllegalArgumentException ignored) {
        }
        return null;
    }

    private Long parseLongSafe(String val) {
        if (val == null || val.isBlank()) return null;
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDateTime parseDateTimeSafe(String val) {
        if (val == null || val.isBlank()) return null;
        String cleaned = val.trim();
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try {
                if (cleaned.length() == 10) {
                    return LocalDate.parse(cleaned, fmt).atStartOfDay();
                }
                return LocalDateTime.parse(cleaned, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private String normalizeDrugName(String raw) {
        if (raw == null) return "";
        String s = raw.replaceAll("(?i)\\*?NF\\*?", " ")
                .replaceAll("\\s+", " ")
                .trim()
                .toUpperCase(Locale.ROOT);
        while (s.endsWith(",") || s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }

    private String normalizeText(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return truncate(raw.replaceAll("\\s+", " ").trim().toUpperCase(Locale.ROOT), 64);
    }

    private boolean isPlaceholder(String val) {
        return val == null || PLACEHOLDERS.contains(val.trim().toUpperCase(Locale.ROOT));
    }

    private String trimToNull(String val, int maxLen) {
        if (val == null) return null;
        String s = val.trim();
        if (s.isEmpty()) return null;
        return truncate(s, maxLen);
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
