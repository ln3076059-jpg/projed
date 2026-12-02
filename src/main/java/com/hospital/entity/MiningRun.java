package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mining_runs")
public class MiningRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_code", nullable = false, unique = true, length = 64)
    private String runCode;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "preprocessing_run_id")
    private Long preprocessingRunId;

    @Column(name = "split_manifest_id")
    private Long splitManifestId;

    @Column(name = "dataset_version_id")
    private Long datasetVersionId;

    @Column(name = "algorithm_name", nullable = false, length = 32)
    private String algorithmName;

    @Column(name = "transaction_method", nullable = false, length = 32)
    private String transactionMethod;

    @Column(name = "split_scope", nullable = false, length = 24)
    private String splitScope = "TRAIN";

    @Column(name = "min_support", nullable = false)
    private Double minSupport;

    @Column(name = "min_confidence", nullable = false)
    private Double minConfidence;

    @Column(name = "min_lift", nullable = false)
    private Double minLift;

    @Column(name = "min_support_count", nullable = false)
    private Integer minSupportCount = 2;

    @Column(name = "max_itemset_size", nullable = false)
    private Integer maxItemsetSize = 3;

    @Column(name = "total_transactions", nullable = false)
    private Long totalTransactions = 0L;

    @Column(name = "frequent_itemset_count", nullable = false)
    private Long frequentItemsetCount = 0L;

    @Column(name = "rule_count", nullable = false)
    private Long ruleCount = 0L;

    @Column(name = "itemset_mining_ms", nullable = false)
    private Long itemsetMiningMs = 0L;

    @Column(name = "rule_gen_ms", nullable = false)
    private Long ruleGenMs = 0L;

    @Column(name = "execution_time_ms", nullable = false)
    private Long executionTimeMs = 0L;

    @Column(name = "memory_used_bytes", nullable = false)
    private Long memoryUsedBytes = 0L;

    @Column(name = "config_snapshot_json", columnDefinition = "TEXT")
    private String configSnapshotJson;

    @Column(name = "random_seed")
    private Long randomSeed = 42L;

    @Column(name = "git_commit_sha", length = 64)
    private String gitCommitSha;

    @Column(name = "dataset_checksum", length = 128)
    private String datasetChecksum;

    @Column(nullable = false, length = 24)
    private String status = "PENDING";

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRunCode() { return runCode; }
    public void setRunCode(String runCode) { this.runCode = runCode; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public Long getSplitManifestId() { return splitManifestId; }
    public void setSplitManifestId(Long splitManifestId) { this.splitManifestId = splitManifestId; }
    public Long getDatasetVersionId() { return datasetVersionId; }
    public void setDatasetVersionId(Long datasetVersionId) { this.datasetVersionId = datasetVersionId; }
    public String getAlgorithmName() { return algorithmName; }
    public void setAlgorithmName(String algorithmName) { this.algorithmName = algorithmName; }
    public String getTransactionMethod() { return transactionMethod; }
    public void setTransactionMethod(String transactionMethod) { this.transactionMethod = transactionMethod; }
    public String getSplitScope() { return splitScope; }
    public void setSplitScope(String splitScope) { this.splitScope = splitScope; }
    public Double getMinSupport() { return minSupport; }
    public void setMinSupport(Double minSupport) { this.minSupport = minSupport; }
    public Double getMinConfidence() { return minConfidence; }
    public void setMinConfidence(Double minConfidence) { this.minConfidence = minConfidence; }
    public Double getMinLift() { return minLift; }
    public void setMinLift(Double minLift) { this.minLift = minLift; }
    public Integer getMinSupportCount() { return minSupportCount; }
    public void setMinSupportCount(Integer minSupportCount) { this.minSupportCount = minSupportCount; }
    public Integer getMaxItemsetSize() { return maxItemsetSize; }
    public void setMaxItemsetSize(Integer maxItemsetSize) { this.maxItemsetSize = maxItemsetSize; }
    public Long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(Long totalTransactions) { this.totalTransactions = totalTransactions; }
    public Long getFrequentItemsetCount() { return frequentItemsetCount; }
    public void setFrequentItemsetCount(Long frequentItemsetCount) { this.frequentItemsetCount = frequentItemsetCount; }
    public Long getRuleCount() { return ruleCount; }
    public void setRuleCount(Long ruleCount) { this.ruleCount = ruleCount; }
    public Long getItemsetMiningMs() { return itemsetMiningMs; }
    public void setItemsetMiningMs(Long itemsetMiningMs) { this.itemsetMiningMs = itemsetMiningMs; }
    public Long getRuleGenMs() { return ruleGenMs; }
    public void setRuleGenMs(Long ruleGenMs) { this.ruleGenMs = ruleGenMs; }
    public Long getExecutionTimeMs() { return executionTimeMs; }
    public void setExecutionTimeMs(Long executionTimeMs) { this.executionTimeMs = executionTimeMs; }
    public Long getMemoryUsedBytes() { return memoryUsedBytes; }
    public void setMemoryUsedBytes(Long memoryUsedBytes) { this.memoryUsedBytes = memoryUsedBytes; }
    public String getConfigSnapshotJson() { return configSnapshotJson; }
    public void setConfigSnapshotJson(String configSnapshotJson) { this.configSnapshotJson = configSnapshotJson; }
    public Long getRandomSeed() { return randomSeed; }
    public void setRandomSeed(Long randomSeed) { this.randomSeed = randomSeed; }
    public String getGitCommitSha() { return gitCommitSha; }
    public void setGitCommitSha(String gitCommitSha) { this.gitCommitSha = gitCommitSha; }
    public String getDatasetChecksum() { return datasetChecksum; }
    public void setDatasetChecksum(String datasetChecksum) { this.datasetChecksum = datasetChecksum; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
