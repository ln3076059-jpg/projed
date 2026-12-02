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
import java.security.MessageDigest;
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

    private static final Map<String, String> CLINICAL_SYNONYMS = Map.ofEntries(
            Map.entry("ACETYLSALICYLIC ACID", "ASPIRIN"),
            Map.entry("ASA", "ASPIRIN"),
            Map.entry("PARACETAMOL", "ACETAMINOPHEN"),
            Map.entry("FRUSEMIDE", "FUROSEMIDE"),
            Map.entry("KCL", "POTASSIUM CHLORIDE"),
            Map.entry("NACL 0.9%", "0.9% SODIUM CHLORIDE"),
            Map.entry("NORMAL SALINE", "0.9% SODIUM CHLORIDE"),
            Map.entry("DEXTROSE 5% IN WATER", "D5W")
    );

    public record NormalizationResult(String canonicalName, String mappingSource, double confidence, String reason) {}

    private final DatasetRepository datasetRepository;
    private final DatasetVersionRepository datasetVersionRepository;
    private final PreprocessingConfigRepository preprocessingConfigRepository;
    private final PreprocessingRunRepository preprocessingRunRepository;
    private final SplitManifestRepository splitManifestRepository;
    private final RawPrescriptionRepository rawPrescriptionRepository;
    private final CleanedPrescriptionRepository cleanedPrescriptionRepository;
    private final DrugMappingRepository drugMappingRepository;
    private final VersionedDrugMappingRepository versionedDrugMappingRepository;
    private final DataQualityReportRepository dataQualityReportRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final ModelVersionRepository modelVersionRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.storage.datasets-dir:datasets}")
    private String datasetsDir;

    public DataPreprocessingService(
            DatasetRepository datasetRepository,
            DatasetVersionRepository datasetVersionRepository,
            PreprocessingConfigRepository preprocessingConfigRepository,
            PreprocessingRunRepository preprocessingRunRepository,
            SplitManifestRepository splitManifestRepository,
            RawPrescriptionRepository rawPrescriptionRepository,
            CleanedPrescriptionRepository cleanedPrescriptionRepository,
            DrugMappingRepository drugMappingRepository,
            VersionedDrugMappingRepository versionedDrugMappingRepository,
            DataQualityReportRepository dataQualityReportRepository,
            MiningTransactionRepository miningTransactionRepository,
            ModelVersionRepository modelVersionRepository,
            AuditLogService auditLogService) {
        this.datasetRepository = datasetRepository;
        this.datasetVersionRepository = datasetVersionRepository;
        this.preprocessingConfigRepository = preprocessingConfigRepository;
        this.preprocessingRunRepository = preprocessingRunRepository;
        this.splitManifestRepository = splitManifestRepository;
        this.rawPrescriptionRepository = rawPrescriptionRepository;
        this.cleanedPrescriptionRepository = cleanedPrescriptionRepository;
        this.drugMappingRepository = drugMappingRepository;
        this.versionedDrugMappingRepository = versionedDrugMappingRepository;
        this.dataQualityReportRepository = dataQualityReportRepository;
        this.miningTransactionRepository = miningTransactionRepository;
        this.modelVersionRepository = modelVersionRepository;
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
        if (!originalName.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new BusinessValidationException("Chỉ hỗ trợ định dạng tệp .csv.");
        }
        Path rawDir = Paths.get(datasetsDir, "raw");
        Files.createDirectories(rawDir);
        String safeFileName = Path.of(originalName).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        Path targetPath = rawDir.resolve(System.currentTimeMillis() + "_" + safeFileName);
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

        ensureDatasetVersion(dataset, csvPath);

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
        return runVersionedPreprocessing(datasetId, transactionMethod, excludeBaseFluids, 1, 30, seed, username);
    }

    @Transactional
    public DataQualityReport runVersionedPreprocessing(
            Long datasetId,
            String transactionMethod,
            boolean excludeBaseFluids,
            int temporalWindowDays,
            int temporalMaxSpanDays,
            long seed,
            String username) throws IOException {
        Dataset dataset = datasetRepository.findById(datasetId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dataset ID=" + datasetId));

        String normalizedMethod;
        if ("BOTH".equalsIgnoreCase(transactionMethod)) {
            normalizedMethod = "BOTH";
        } else if ("TEMPORAL".equalsIgnoreCase(transactionMethod)) {
            normalizedMethod = "TEMPORAL";
        } else {
            normalizedMethod = "ADMISSION";
        }

        List<RawPrescription> rawRows = rawPrescriptionRepository.findByDatasetId(datasetId);
        if (rawRows.isEmpty()) {
            throw new BusinessValidationException("Dataset chưa có dữ liệu gốc để tiền xử lý.");
        }

        DatasetVersion datasetVersion = ensureDatasetVersion(dataset, dataset.getFilePath() != null ? Paths.get(dataset.getFilePath()) : null);

        String cfgCode = String.format("CFG-%s-BASE%d-W%d-MAX%d-S%d",
                normalizedMethod, excludeBaseFluids ? 1 : 0, Math.max(1, temporalWindowDays), Math.max(1, temporalMaxSpanDays), seed);
        PreprocessingConfig config = preprocessingConfigRepository.findByConfigCode(cfgCode).orElseGet(() -> {
            PreprocessingConfig c = new PreprocessingConfig();
            c.setConfigCode(cfgCode);
            c.setExcludeBaseFluids(excludeBaseFluids);
            c.setTemporalWindowDays(Math.max(1, temporalWindowDays));
            c.setTemporalMaxSpanDays(Math.max(1, temporalMaxSpanDays));
            c.setDeduplicateSameDay(true);
            c.setNormalizationRulesVersion("v2.0");
            c.setRandomSeed(seed);
            return preprocessingConfigRepository.save(c);
        });

        PreprocessingRun preRun = new PreprocessingRun();
        preRun.setRunCode("PR-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        preRun.setDatasetId(datasetId);
        preRun.setDatasetVersionId(datasetVersion.getId());
        preRun.setConfigId(config.getId());
        preRun.setTransactionMethod(normalizedMethod);
        preRun.setExcludeBaseFluids(excludeBaseFluids);
        preRun.setRandomSeed(seed);
        preRun.setTotalRawRows((long) rawRows.size());
        preRun.setCreatedBy(username);
        preRun.setStatus("RUNNING");
        preRun = preprocessingRunRepository.save(preRun);

        long duplicateRows = 0;
        long missingDrugRows = 0;
        long missingHadmRows = 0;
        long invalidDateRows = 0;
        long baseFluidRows = 0;
        long validRows = 0;
        long removedRows = 0;
        long unmappedDrugsCount = 0;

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
        Map<String, NormalizationResult> canonicalNormInfo = new HashMap<>();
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
            cleaned.setPreprocessingRunId(preRun.getId());
            cleaned.setRawId(raw.getId());
            cleaned.setSubjectId(raw.getSubjectId());
            cleaned.setHadmId(raw.getHadmId());
            cleaned.setRoute(normalizeText(raw.getRoute()));

            LocalDateTime start = parseDateTimeSafe(raw.getStartdate());
            LocalDateTime end = parseDateTimeSafe(raw.getEnddate());
            cleaned.setStartdate(start);
            cleaned.setEnddate(end);

            NormalizationResult rawNorm = normalizeDrugNameWithAudit(raw.getDrug(), "FALLBACK_RAW");
            NormalizationResult genericNorm = normalizeDrugNameWithAudit(raw.getDrugNameGeneric(), "EXACT_GENERIC");
            NormalizationResult chosenNorm = !isPlaceholder(genericNorm.canonicalName()) ? genericNorm : rawNorm;

            cleaned.setDrugNormalized(truncate(rawNorm.canonicalName(), 191));
            cleaned.setDrugGenericStd(truncate(chosenNorm.canonicalName(), 191));

            String reason = null;
            if (raw.getSubjectId() == null || raw.getHadmId() == null) {
                reason = "MISSING_HADM_OR_SUBJECT";
                missingHadmRows++;
            } else if (isPlaceholder(chosenNorm.canonicalName())) {
                reason = "MISSING_DRUG_NAME";
                missingDrugRows++;
                unmappedDrugsCount++;
            } else if (excludeBaseFluids && "BASE".equalsIgnoreCase(raw.getDrugType())) {
                reason = "IV_BASE_CARRIER_FLUID";
                baseFluidRows++;
            } else if (start != null && end != null && end.isBefore(start)) {
                reason = "INVALID_DATE_RANGE";
                invalidDateRows++;
            } else {
                String dedupKey = raw.getHadmId() + "|" + (start != null ? start.toLocalDate() : "NO_START")
                        + "|" + (end != null ? end.toLocalDate() : "NO_END")
                        + "|" + chosenNorm.canonicalName() + "|" + (cleaned.getRoute() != null ? cleaned.getRoute() : "");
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
                canonicalCounts.merge(chosenNorm.canonicalName(), 1L, Long::sum);
                canonicalNormInfo.putIfAbsent(chosenNorm.canonicalName(), chosenNorm);
                if (raw.getDrug() != null) {
                    canonicalVariants.computeIfAbsent(chosenNorm.canonicalName(), k -> new TreeSet<>()).add(raw.getDrug().trim());
                }
                validCleaned.add(cleaned);
            }
            cleanedList.add(cleaned);
        }

        List<Map.Entry<String, Long>> sortedDrugs = new ArrayList<>(canonicalCounts.entrySet());
        sortedDrugs.sort((a, b) -> {
            int cmp = Long.compare(b.getValue(), a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
        });

        List<VersionedDrugMapping> versionedMappings = new ArrayList<>(sortedDrugs.size());
        Map<String, String> nameToCode = new HashMap<>();
        int codeIndex = 1;
        for (Map.Entry<String, Long> entry : sortedDrugs) {
            String drugCode = String.format("D%04d", codeIndex++);
            NormalizationResult nr = canonicalNormInfo.get(entry.getKey());
            Set<String> variants = canonicalVariants.getOrDefault(entry.getKey(), Collections.emptySet());
            String joinedVariants = String.join("; ", variants);

            VersionedDrugMapping vdm = new VersionedDrugMapping();
            vdm.setPreprocessingRunId(preRun.getId());
            vdm.setDatasetId(datasetId);
            vdm.setDrugCode(drugCode);
            vdm.setCanonicalName(truncate(entry.getKey(), 191));
            vdm.setMappingSource(nr != null ? nr.mappingSource() : "NORMALIZATION_V2");
            vdm.setMappingConfidence(nr != null ? nr.confidence() : 1.0);
            vdm.setMappingReason(truncate(nr != null ? nr.reason() : "Normalized generic name", 255));
            vdm.setOriginalVariants(joinedVariants);
            vdm.setOccurrenceCount(entry.getValue());
            versionedMappings.add(vdm);
            nameToCode.put(entry.getKey(), drugCode);
        }
        versionedMappings = versionedDrugMappingRepository.saveAll(versionedMappings);

        // Đồng bộ bảng drug_mappings phục vụ UI cũ khi KHÔNG có mô hình APPROVED/ACTIVE đang khóa mapping cũ trên dataset này
        Map<String, DrugMapping> legacyMappingByCode = new HashMap<>();
        boolean hasApprovedModelOnDataset = modelVersionRepository.existsByDatasetIdAndLifecycleStatusIn(
                datasetId, List.of("APPROVED", "ACTIVE"));
        if (!hasApprovedModelOnDataset) {
            drugMappingRepository.deleteByDatasetId(datasetId);
            drugMappingRepository.flush();
            List<DrugMapping> legacyToSave = new ArrayList<>(versionedMappings.size());
            for (VersionedDrugMapping vdm : versionedMappings) {
                DrugMapping dm = new DrugMapping();
                dm.setDatasetId(datasetId);
                dm.setPreprocessingRunId(preRun.getId());
                dm.setDrugCode(vdm.getDrugCode());
                dm.setCanonicalName(vdm.getCanonicalName());
                dm.setMappingSource(vdm.getMappingSource());
                dm.setMappingConfidence(vdm.getMappingConfidence());
                dm.setMappingReason(vdm.getMappingReason());
                dm.setOriginalVariants(vdm.getOriginalVariants());
                dm.setOccurrenceCount(vdm.getOccurrenceCount());
                legacyToSave.add(dm);
            }
            for (DrugMapping saved : drugMappingRepository.saveAll(legacyToSave)) {
                legacyMappingByCode.put(saved.getDrugCode(), saved);
            }
        } else {
            // Giữ nguyên mapping cũ nếu có mô hình đã phê duyệt, vẫn cung cấp bản đồ code để liên kết an toàn
            for (DrugMapping existing : drugMappingRepository.findByDatasetIdOrderByOccurrenceCountDesc(datasetId)) {
                legacyMappingByCode.put(existing.getDrugCode(), existing);
            }
        }

        for (CleanedPrescription cp : validCleaned) {
            String code = nameToCode.get(cp.getDrugGenericStd());
            if (code != null) {
                cp.setDrugCode(code);
            }
        }
        saveCleanedInBatches(cleanedList);

        Map<Long, String> patientSplits = splitPatientsBySeed(uniquePatients, seed);
        SplitManifest splitManifest = verifyAndSaveSplitManifest(preRun.getId(), datasetId, seed, patientSplits);

        List<String> methodsToBuild = "BOTH".equals(normalizedMethod)
                ? List.of("ADMISSION", "TEMPORAL")
                : List.of(normalizedMethod);

        List<MiningTransaction> allBuiltTransactions = new ArrayList<>();
        long temporalSkippedMissingDate = 0L;
        for (String m : methodsToBuild) {
            TxBuildResult built = buildTransactions(datasetId, preRun.getId(), splitManifest.getId(),
                    validCleaned, legacyMappingByCode, patientSplits, m, config.getTemporalMaxSpanDays());
            temporalSkippedMissingDate += built.temporalSkippedMissingDate();
            allBuiltTransactions.addAll(built.transactions());
        }
        saveTransactionsInBatches(allBuiltTransactions);

        long trainTxCount = allBuiltTransactions.stream().filter(t -> "TRAIN".equals(t.getSplitSet())).count();
        long valTxCount = allBuiltTransactions.stream().filter(t -> "VALIDATION".equals(t.getSplitSet())).count();
        long testTxCount = allBuiltTransactions.stream().filter(t -> "TEST".equals(t.getSplitSet())).count();
        splitManifest.setTrainTransactions(trainTxCount);
        splitManifest.setValTransactions(valTxCount);
        splitManifest.setTestTransactions(testTxCount);
        splitManifestRepository.save(splitManifest);

        preRun.setValidRows(validRows);
        preRun.setRemovedRows(removedRows);
        preRun.setUniqueStdDrugs((long) versionedMappings.size());
        preRun.setUnmappedCount(unmappedDrugsCount);
        preRun.setStatus("COMPLETED");
        preprocessingRunRepository.save(preRun);

        exportArtifacts(datasetId, preRun.getRunCode(), rawRows.size(), validRows, removedRows, duplicateRows,
                missingDrugRows, missingHadmRows, invalidDateRows, baseFluidRows, versionedMappings, validCleaned, allBuiltTransactions);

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
        report.setPreprocessingRunId(preRun.getId());
        report.setTotalRawRows((long) rawRows.size());
        report.setValidRows(validRows);
        report.setRemovedRows(removedRows);
        report.setDuplicateRows(duplicateRows);
        report.setMissingDrugRows(missingDrugRows);
        report.setMissingHadmRows(missingHadmRows);
        report.setInvalidDateRows(invalidDateRows);
        report.setUnmappedDrugsCount(unmappedDrugsCount);
        report.setTemporalSkippedMissingDate(temporalSkippedMissingDate);
        report.setUniquePatients((long) uniquePatients.size());
        report.setUniqueAdmissions((long) uniqueAdmissions.size());
        report.setUniqueRawDrugs((long) uniqueRawDrugs.size());
        report.setUniqueStdDrugs((long) versionedMappings.size());
        report.setMissingStatsJson(objectMapper.writeValueAsString(missingRates));
        report.setSummaryNotes(String.format(
                "Run=%s | Method=%s | ExcludeBaseFluids=%s (%d dòng) | Seed=%d | Transactions=%d (TemporalSkippedMissingDate=%d)",
                preRun.getRunCode(), normalizedMethod, excludeBaseFluids, baseFluidRows, seed, allBuiltTransactions.size(), temporalSkippedMissingDate));
        report = dataQualityReportRepository.save(report);

        dataset.setStatus("PREPROCESSED");
        datasetRepository.save(dataset);

        auditLogService.log(username, "PREPROCESS_DATASET", "PreprocessingRun#" + preRun.getId(),
                "Dataset#" + datasetId + ", Valid=" + validRows + ", Method=" + normalizedMethod + ", Transactions=" + allBuiltTransactions.size());
        return report;
    }

    private DatasetVersion ensureDatasetVersion(Dataset dataset, Path csvPath) {
        Optional<DatasetVersion> existing = datasetVersionRepository.findByDatasetIdAndVersionTag(dataset.getId(), dataset.getVersionLabel());
        if (existing.isPresent()) {
            return existing.get();
        }
        DatasetVersion dv = new DatasetVersion();
        dv.setDatasetId(dataset.getId());
        dv.setVersionTag(dataset.getVersionLabel() != null ? dataset.getVersionLabel() : "v1.0");
        dv.setRowCount(dataset.getTotalRows());
        dv.setPatientCount(dataset.getPatientCount());
        dv.setAdmissionCount(dataset.getAdmissionCount());
        if (csvPath != null && Files.exists(csvPath)) {
            try {
                dv.setFileSizeBytes(Files.size(csvPath));
                dv.setSha256Checksum(computeSha256(csvPath));
            } catch (Exception ignored) {
            }
        }
        return datasetVersionRepository.save(dv);
    }

    private SplitManifest verifyAndSaveSplitManifest(
            Long preprocessingRunId,
            Long datasetId,
            long seed,
            Map<Long, String> patientSplits) {
        Set<Long> trainP = new HashSet<>();
        Set<Long> valP = new HashSet<>();
        Set<Long> testP = new HashSet<>();
        for (Map.Entry<Long, String> e : patientSplits.entrySet()) {
            switch (e.getValue()) {
                case "TRAIN" -> trainP.add(e.getKey());
                case "VALIDATION" -> valP.add(e.getKey());
                case "TEST" -> testP.add(e.getKey());
                default -> throw new BusinessValidationException("Nhãn phân chia không hợp lệ: " + e.getValue());
            }
        }
        if (!Collections.disjoint(trainP, valP)
                || !Collections.disjoint(trainP, testP)
                || !Collections.disjoint(valP, testP)) {
            throw new BusinessValidationException("Phát hiện rò rỉ bệnh nhân giữa các tập TRAIN/VALIDATION/TEST.");
        }

        SplitManifest manifest = new SplitManifest();
        manifest.setManifestCode("SM-" + preprocessingRunId + "-S" + seed);
        manifest.setPreprocessingRunId(preprocessingRunId);
        manifest.setDatasetId(datasetId);
        manifest.setGroupByColumn("subject_id");
        manifest.setRandomSeed(seed);
        manifest.setTrainPatients((long) trainP.size());
        manifest.setValPatients((long) valP.size());
        manifest.setTestPatients((long) testP.size());
        manifest.setDisjointVerified(true);
        try {
            Map<String, String> strMap = new TreeMap<>();
            patientSplits.forEach((k, v) -> strMap.put(String.valueOf(k), v));
            manifest.setPatientAssignmentsJson(truncate(objectMapper.writeValueAsString(strMap), 65000));
        } catch (Exception ignored) {
        }
        return splitManifestRepository.save(manifest);
    }

    public Map<Long, String> splitPatientsBySeed(Set<Long> uniquePatients, long seed) {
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

    private record TxBuildResult(List<MiningTransaction> transactions, long temporalSkippedMissingDate) {}

    private TxBuildResult buildTransactions(
            Long datasetId,
            Long preprocessingRunId,
            Long splitManifestId,
            List<CleanedPrescription> validCleaned,
            Map<String, DrugMapping> legacyMappingByCode,
            Map<Long, String> patientSplits,
            String method,
            int temporalMaxSpanDays) {

        List<MiningTransaction> result = new ArrayList<>();
        long temporalSkippedMissingDate = 0L;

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
                tx.setPreprocessingRunId(preprocessingRunId);
                tx.setSplitManifestId(splitManifestId);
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
                    DrugMapping dm = legacyMappingByCode.get(code);
                    if (dm != null) item.setDrugMappingId(dm.getId());
                    tx.getItems().add(item);
                }
                result.add(tx);
            }
        } else {
            Map<String, Set<String>> bucketDrugs = new TreeMap<>();
            Map<String, Long> bucketSubject = new HashMap<>();
            Map<String, Long> bucketHadm = new HashMap<>();
            Map<String, LocalDate> bucketDate = new HashMap<>();

            for (CleanedPrescription cp : validCleaned) {
                if (cp.getStartdate() == null || cp.getDrugCode() == null) {
                    temporalSkippedMissingDate++;
                    continue;
                }
                LocalDate start = cp.getStartdate().toLocalDate();
                LocalDate end = cp.getEnddate() != null ? cp.getEnddate().toLocalDate() : start;
                if (end.isBefore(start)) continue;
                LocalDate cappedEnd = end.isAfter(start.plusDays(temporalMaxSpanDays))
                        ? start.plusDays(temporalMaxSpanDays)
                        : end;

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
                tx.setPreprocessingRunId(preprocessingRunId);
                tx.setSplitManifestId(splitManifestId);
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
                    DrugMapping dm = legacyMappingByCode.get(code);
                    if (dm != null) item.setDrugMappingId(dm.getId());
                    tx.getItems().add(item);
                }
                result.add(tx);
            }
        }
        return new TxBuildResult(result, temporalSkippedMissingDate);
    }

    /**
     * Chuẩn hóa tên thuốc có ranh giới từ rõ ràng:
     * KHÔNG xóa chuỗi "NF" nằm trong từ thuốc hợp lệ (ví dụ INFLUENZA, INTERFERON).
     */
    public NormalizationResult normalizeDrugNameWithAudit(String raw, String baseSource) {
        if (raw == null || raw.isBlank()) {
            return new NormalizationResult("", baseSource, 0.0, "Empty drug string");
        }
        String original = raw.trim();
        // Ranh giới từ cho ký hiệu *NF* (Non-Formulary trong MIMIC-III)
        String s = original.replaceAll("(?i)(?<![A-Z0-9])\\*?NF\\*?(?![A-Z0-9])", " ")
                .replaceAll("\\s+", " ")
                .trim()
                .toUpperCase(Locale.ROOT);
        while (s.endsWith(",") || s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        if (CLINICAL_SYNONYMS.containsKey(s)) {
            String mapped = CLINICAL_SYNONYMS.get(s);
            return new NormalizationResult(mapped, "SYNONYM_DICT", 0.95,
                    "Synonym mapped: " + s + " -> " + mapped);
        }
        boolean modified = !s.equals(original.toUpperCase(Locale.ROOT));
        String source = modified ? "REGEX_CLEANED" : baseSource;
        double conf = "FALLBACK_RAW".equals(baseSource) ? 0.85 : (modified ? 0.95 : 1.0);
        String reason = modified ? "Normalized punctuation / standalone NF token" : "Direct canonical match";
        return new NormalizationResult(s, source, conf, reason);
    }

    public String normalizeDrugName(String raw) {
        return normalizeDrugNameWithAudit(raw, "EXACT_GENERIC").canonicalName();
    }

    private void exportArtifacts(
            Long datasetId,
            String preRunCode,
            long totalRaw,
            long validRows,
            long removedRows,
            long duplicateRows,
            long missingDrugRows,
            long missingHadmRows,
            long invalidDateRows,
            long baseFluidRows,
            List<VersionedDrugMapping> mappings,
            List<CleanedPrescription> validCleaned,
            List<MiningTransaction> transactions) throws IOException {
        Path processedDir = Paths.get(datasetsDir, "processed");
        Path txDir = Paths.get(datasetsDir, "transactions");
        Files.createDirectories(processedDir);
        Files.createDirectories(txDir);

        try (BufferedWriter writer = Files.newBufferedWriter(processedDir.resolve("drug_mapping.csv"), StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("dataset_id", "preprocessing_run", "drug_code", "canonical_name", "mapping_source", "mapping_confidence", "occurrence_count", "original_variants").build())) {
            for (VersionedDrugMapping m : mappings) {
                printer.printRecord(datasetId, preRunCode, m.getDrugCode(), m.getCanonicalName(),
                        m.getMappingSource(), m.getMappingConfidence(), m.getOccurrenceCount(), m.getOriginalVariants());
            }
        }

        try (BufferedWriter writer = Files.newBufferedWriter(processedDir.resolve("cleaned_prescriptions.csv"), StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("subject_id", "hadm_id", "drug_code", "drug_generic_std", "route", "startdate", "enddate").build())) {
            for (CleanedPrescription cp : validCleaned) {
                printer.printRecord(cp.getSubjectId(), cp.getHadmId(), cp.getDrugCode(), cp.getDrugGenericStd(),
                        cp.getRoute(), cp.getStartdate(), cp.getEnddate());
            }
        }

        try (BufferedWriter writer = Files.newBufferedWriter(processedDir.resolve("preprocessing_summary.csv"), StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("metric", "value").build())) {
            printer.printRecord("dataset_id", datasetId);
            printer.printRecord("preprocessing_run_code", preRunCode);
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

    private String computeSha256(Path file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] bytes = Files.readAllBytes(file);
        byte[] digest = md.digest(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) sb.append(String.format("%02x", b));
        return sb.toString();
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
            if (target.equalsIgnoreCase(key)) return true;
        }
        return false;
    }

    private String getCol(CSVRecord record, String name) {
        try {
            if (record.isMapped(name)) return record.get(name);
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
                if (cleaned.length() == 10) return LocalDate.parse(cleaned, fmt).atStartOfDay();
                return LocalDateTime.parse(cleaned, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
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
