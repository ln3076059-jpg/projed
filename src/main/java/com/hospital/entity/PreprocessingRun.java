package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "preprocessing_runs")
public class PreprocessingRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_code", nullable = false, unique = true, length = 64)
    private String runCode;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "dataset_version_id")
    private Long datasetVersionId;

    @Column(name = "config_id")
    private Long configId;

    @Column(name = "transaction_method", nullable = false, length = 32)
    private String transactionMethod = "BOTH";

    @Column(name = "exclude_base_fluids", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean excludeBaseFluids = true;

    @Column(name = "random_seed", nullable = false)
    private Long randomSeed = 42L;

    @Column(name = "total_raw_rows", nullable = false)
    private Long totalRawRows = 0L;

    @Column(name = "valid_rows", nullable = false)
    private Long validRows = 0L;

    @Column(name = "removed_rows", nullable = false)
    private Long removedRows = 0L;

    @Column(name = "unique_std_drugs", nullable = false)
    private Long uniqueStdDrugs = 0L;

    @Column(name = "unmapped_count", nullable = false)
    private Long unmappedCount = 0L;

    @Column(nullable = false, length = 32)
    private String status = "COMPLETED";

    @Column(name = "is_locked", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean isLocked = false;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRunCode() { return runCode; }
    public void setRunCode(String runCode) { this.runCode = runCode; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getDatasetVersionId() { return datasetVersionId; }
    public void setDatasetVersionId(Long datasetVersionId) { this.datasetVersionId = datasetVersionId; }
    public Long getConfigId() { return configId; }
    public void setConfigId(Long configId) { this.configId = configId; }
    public String getTransactionMethod() { return transactionMethod; }
    public void setTransactionMethod(String transactionMethod) { this.transactionMethod = transactionMethod; }
    public Boolean getExcludeBaseFluids() { return excludeBaseFluids; }
    public void setExcludeBaseFluids(Boolean excludeBaseFluids) { this.excludeBaseFluids = excludeBaseFluids; }
    public Long getRandomSeed() { return randomSeed; }
    public void setRandomSeed(Long randomSeed) { this.randomSeed = randomSeed; }
    public Long getTotalRawRows() { return totalRawRows; }
    public void setTotalRawRows(Long totalRawRows) { this.totalRawRows = totalRawRows; }
    public Long getValidRows() { return validRows; }
    public void setValidRows(Long validRows) { this.validRows = validRows; }
    public Long getRemovedRows() { return removedRows; }
    public void setRemovedRows(Long removedRows) { this.removedRows = removedRows; }
    public Long getUniqueStdDrugs() { return uniqueStdDrugs; }
    public void setUniqueStdDrugs(Long uniqueStdDrugs) { this.uniqueStdDrugs = uniqueStdDrugs; }
    public Long getUnmappedCount() { return unmappedCount; }
    public void setUnmappedCount(Long unmappedCount) { this.unmappedCount = unmappedCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Boolean getIsLocked() { return isLocked; }
    public void setIsLocked(Boolean locked) { isLocked = locked; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
