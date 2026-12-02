package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "drug_mappings")
public class DrugMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "drug_code", nullable = false, length = 64)
    private String drugCode;

    @Column(name = "canonical_name", nullable = false, length = 191)
    private String canonicalName;

    @Column(name = "original_variants", columnDefinition = "TEXT")
    private String originalVariants;

    @Column(name = "occurrence_count", nullable = false)
    private Long occurrenceCount = 0L;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public String getDrugCode() { return drugCode; }
    public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
    public String getCanonicalName() { return canonicalName; }
    public void setCanonicalName(String canonicalName) { this.canonicalName = canonicalName; }
    public String getOriginalVariants() { return originalVariants; }
    public void setOriginalVariants(String originalVariants) { this.originalVariants = originalVariants; }
    public Long getOccurrenceCount() { return occurrenceCount; }
    public void setOccurrenceCount(Long occurrenceCount) { this.occurrenceCount = occurrenceCount; }
}
