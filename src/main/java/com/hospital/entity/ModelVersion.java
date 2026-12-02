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

    @Column(name = "lifecycle_status", nullable = false, length = 32)
    private String lifecycleStatus = "DRAFT";

    @Column(name = "dataset_version_id")
    private Long datasetVersionId;

    @Column(name = "preprocessing_run_id")
    private Long preprocessingRunId;

    @Column(name = "mapping_version_tag", length = 64)
    private String mappingVersionTag;

    @Column(name = "split_manifest_id")
    private Long splitManifestId;

    @Column(name = "validation_eval_id")
    private Long validationEvalId;

    @Column(name = "test_eval_id")
    private Long testEvalId;

    @Column(name = "is_active", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean isActive = false;

    @Column(name = "selection_rationale", columnDefinition = "TEXT")
    private String selectionRationale;

    @Column(name = "approved_by", length = 64)
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "activated_by", length = 64)
    private String activatedBy;

    @Column(name = "activated_at")
    private LocalDateTime activatedAt;

    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    @Version
    @Column(name = "version_lock", nullable = false)
    private Long versionLock = 0L;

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
    public String getLifecycleStatus() { return lifecycleStatus; }
    public void setLifecycleStatus(String lifecycleStatus) { this.lifecycleStatus = lifecycleStatus; }
    public Long getDatasetVersionId() { return datasetVersionId; }
    public void setDatasetVersionId(Long datasetVersionId) { this.datasetVersionId = datasetVersionId; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public String getMappingVersionTag() { return mappingVersionTag; }
    public void setMappingVersionTag(String mappingVersionTag) { this.mappingVersionTag = mappingVersionTag; }
    public Long getSplitManifestId() { return splitManifestId; }
    public void setSplitManifestId(Long splitManifestId) { this.splitManifestId = splitManifestId; }
    public Long getValidationEvalId() { return validationEvalId; }
    public void setValidationEvalId(Long validationEvalId) { this.validationEvalId = validationEvalId; }
    public Long getTestEvalId() { return testEvalId; }
    public void setTestEvalId(Long testEvalId) { this.testEvalId = testEvalId; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean active) { isActive = active; }
    public String getSelectionRationale() { return selectionRationale; }
    public void setSelectionRationale(String selectionRationale) { this.selectionRationale = selectionRationale; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
    public String getActivatedBy() { return activatedBy; }
    public void setActivatedBy(String activatedBy) { this.activatedBy = activatedBy; }
    public LocalDateTime getActivatedAt() { return activatedAt; }
    public void setActivatedAt(LocalDateTime activatedAt) { this.activatedAt = activatedAt; }
    public LocalDateTime getArchivedAt() { return archivedAt; }
    public void setArchivedAt(LocalDateTime archivedAt) { this.archivedAt = archivedAt; }
    public Long getVersionLock() { return versionLock; }
    public void setVersionLock(Long versionLock) { this.versionLock = versionLock; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
