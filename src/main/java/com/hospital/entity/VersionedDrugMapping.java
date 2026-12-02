package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "versioned_drug_mappings")
public class VersionedDrugMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "preprocessing_run_id", nullable = false)
    private Long preprocessingRunId;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "drug_code", nullable = false, length = 64)
    private String drugCode;

    @Column(name = "canonical_name", nullable = false, length = 191)
    private String canonicalName;

    @Column(name = "mapping_source", nullable = false, length = 64)
    private String mappingSource = "NORMALIZATION_V2";

    @Column(name = "mapping_confidence", nullable = false)
    private Double mappingConfidence = 1.0;

    @Column(name = "mapping_reason", length = 255)
    private String mappingReason;

    @Column(name = "original_variants", columnDefinition = "TEXT")
    private String originalVariants;

    @Column(name = "occurrence_count", nullable = false)
    private Long occurrenceCount = 0L;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public String getDrugCode() { return drugCode; }
    public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
    public String getCanonicalName() { return canonicalName; }
    public void setCanonicalName(String canonicalName) { this.canonicalName = canonicalName; }
    public String getMappingSource() { return mappingSource; }
    public void setMappingSource(String mappingSource) { this.mappingSource = mappingSource; }
    public Double getMappingConfidence() { return mappingConfidence; }
    public void setMappingConfidence(Double mappingConfidence) { this.mappingConfidence = mappingConfidence; }
    public String getMappingReason() { return mappingReason; }
    public void setMappingReason(String mappingReason) { this.mappingReason = mappingReason; }
    public String getOriginalVariants() { return originalVariants; }
    public void setOriginalVariants(String originalVariants) { this.originalVariants = originalVariants; }
    public Long getOccurrenceCount() { return occurrenceCount; }
    public void setOccurrenceCount(Long occurrenceCount) { this.occurrenceCount = occurrenceCount; }
}
