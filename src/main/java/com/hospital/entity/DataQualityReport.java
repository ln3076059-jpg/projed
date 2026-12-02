package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "data_quality_reports")
public class DataQualityReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "preprocessing_run_id")
    private Long preprocessingRunId;

    @Column(name = "total_raw_rows", nullable = false)
    private Long totalRawRows = 0L;

    @Column(name = "valid_rows", nullable = false)
    private Long validRows = 0L;

    @Column(name = "removed_rows", nullable = false)
    private Long removedRows = 0L;

    @Column(name = "duplicate_rows", nullable = false)
    private Long duplicateRows = 0L;

    @Column(name = "missing_drug_rows", nullable = false)
    private Long missingDrugRows = 0L;

    @Column(name = "missing_hadm_rows", nullable = false)
    private Long missingHadmRows = 0L;

    @Column(name = "invalid_date_rows", nullable = false)
    private Long invalidDateRows = 0L;

    @Column(name = "unmapped_drugs_count", nullable = false)
    private Long unmappedDrugsCount = 0L;

    @Column(name = "temporal_skipped_missing_date", nullable = false)
    private Long temporalSkippedMissingDate = 0L;

    @Column(name = "unique_patients", nullable = false)
    private Long uniquePatients = 0L;

    @Column(name = "unique_admissions", nullable = false)
    private Long uniqueAdmissions = 0L;

    @Column(name = "unique_raw_drugs", nullable = false)
    private Long uniqueRawDrugs = 0L;

    @Column(name = "unique_std_drugs", nullable = false)
    private Long uniqueStdDrugs = 0L;

    @Column(name = "missing_stats_json", columnDefinition = "TEXT")
    private String missingStatsJson;

    @Column(name = "summary_notes", columnDefinition = "TEXT")
    private String summaryNotes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public Long getTotalRawRows() { return totalRawRows; }
    public void setTotalRawRows(Long totalRawRows) { this.totalRawRows = totalRawRows; }
    public Long getValidRows() { return validRows; }
    public void setValidRows(Long validRows) { this.validRows = validRows; }
    public Long getRemovedRows() { return removedRows; }
    public void setRemovedRows(Long removedRows) { this.removedRows = removedRows; }
    public Long getDuplicateRows() { return duplicateRows; }
    public void setDuplicateRows(Long duplicateRows) { this.duplicateRows = duplicateRows; }
    public Long getMissingDrugRows() { return missingDrugRows; }
    public void setMissingDrugRows(Long missingDrugRows) { this.missingDrugRows = missingDrugRows; }
    public Long getMissingHadmRows() { return missingHadmRows; }
    public void setMissingHadmRows(Long missingHadmRows) { this.missingHadmRows = missingHadmRows; }
    public Long getInvalidDateRows() { return invalidDateRows; }
    public void setInvalidDateRows(Long invalidDateRows) { this.invalidDateRows = invalidDateRows; }
    public Long getUnmappedDrugsCount() { return unmappedDrugsCount; }
    public void setUnmappedDrugsCount(Long unmappedDrugsCount) { this.unmappedDrugsCount = unmappedDrugsCount; }
    public Long getTemporalSkippedMissingDate() { return temporalSkippedMissingDate; }
    public void setTemporalSkippedMissingDate(Long temporalSkippedMissingDate) { this.temporalSkippedMissingDate = temporalSkippedMissingDate; }
    public Long getUniquePatients() { return uniquePatients; }
    public void setUniquePatients(Long uniquePatients) { this.uniquePatients = uniquePatients; }
    public Long getUniqueAdmissions() { return uniqueAdmissions; }
    public void setUniqueAdmissions(Long uniqueAdmissions) { this.uniqueAdmissions = uniqueAdmissions; }
    public Long getUniqueRawDrugs() { return uniqueRawDrugs; }
    public void setUniqueRawDrugs(Long uniqueRawDrugs) { this.uniqueRawDrugs = uniqueRawDrugs; }
    public Long getUniqueStdDrugs() { return uniqueStdDrugs; }
    public void setUniqueStdDrugs(Long uniqueStdDrugs) { this.uniqueStdDrugs = uniqueStdDrugs; }
    public String getMissingStatsJson() { return missingStatsJson; }
    public void setMissingStatsJson(String missingStatsJson) { this.missingStatsJson = missingStatsJson; }
    public String getSummaryNotes() { return summaryNotes; }
    public void setSummaryNotes(String summaryNotes) { this.summaryNotes = summaryNotes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
