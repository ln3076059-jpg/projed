package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "model_versions")
public class ModelVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "version_code", nullable = false, unique = true, length = 64)
    private String versionCode;

    @Column(name = "mining_run_id", nullable = false)
    private Long miningRunId;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "algorithm_name", nullable = false, length = 32)
    private String algorithmName;

    @Column(name = "min_support", nullable = false)
    private Double minSupport;

    @Column(name = "min_confidence", nullable = false)
    private Double minConfidence;

    @Column(name = "min_lift", nullable = false)
    private Double minLift;

    @Column(name = "rule_count", nullable = false)
    private Long ruleCount = 0L;

    @Column(name = "validation_f1_at_5")
    private Double validationF1At5;

    @Column(name = "test_f1_at_5")
    private Double testF1At5;

    @Column(name = "is_active", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean isActive = false;

    @Column(name = "selection_rationale", columnDefinition = "TEXT")
    private String selectionRationale;

    @Column(name = "activated_by", length = 64)
    private String activatedBy;

    @Column(name = "activated_at")
    private LocalDateTime activatedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getVersionCode() { return versionCode; }
    public void setVersionCode(String versionCode) { this.versionCode = versionCode; }
    public Long getMiningRunId() { return miningRunId; }
    public void setMiningRunId(Long miningRunId) { this.miningRunId = miningRunId; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public String getAlgorithmName() { return algorithmName; }
    public void setAlgorithmName(String algorithmName) { this.algorithmName = algorithmName; }
    public Double getMinSupport() { return minSupport; }
    public void setMinSupport(Double minSupport) { this.minSupport = minSupport; }
    public Double getMinConfidence() { return minConfidence; }
    public void setMinConfidence(Double minConfidence) { this.minConfidence = minConfidence; }
    public Double getMinLift() { return minLift; }
    public void setMinLift(Double minLift) { this.minLift = minLift; }
    public Long getRuleCount() { return ruleCount; }
    public void setRuleCount(Long ruleCount) { this.ruleCount = ruleCount; }
    public Double getValidationF1At5() { return validationF1At5; }
    public void setValidationF1At5(Double validationF1At5) { this.validationF1At5 = validationF1At5; }
    public Double getTestF1At5() { return testF1At5; }
    public void setTestF1At5(Double testF1At5) { this.testF1At5 = testF1At5; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean active) { isActive = active; }
    public String getSelectionRationale() { return selectionRationale; }
    public void setSelectionRationale(String selectionRationale) { this.selectionRationale = selectionRationale; }
    public String getActivatedBy() { return activatedBy; }
    public void setActivatedBy(String activatedBy) { this.activatedBy = activatedBy; }
    public LocalDateTime getActivatedAt() { return activatedAt; }
    public void setActivatedAt(LocalDateTime activatedAt) { this.activatedAt = activatedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
