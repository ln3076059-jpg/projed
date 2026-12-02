package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "experiment_runs")
public class ExperimentRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "experiment_code", nullable = false, unique = true, length = 64)
    private String experimentCode;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "preprocessing_run_id")
    private Long preprocessingRunId;

    @Column(name = "split_manifest_id")
    private Long splitManifestId;

    @Column(name = "config_json", columnDefinition = "TEXT")
    private String configJson;

    @Column(name = "git_commit_sha", length = 64)
    private String gitCommitSha;

    @Column(name = "summary_json", columnDefinition = "TEXT")
    private String summaryJson;

    @Column(nullable = false, length = 32)
    private String status = "COMPLETED";

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getExperimentCode() { return experimentCode; }
    public void setExperimentCode(String experimentCode) { this.experimentCode = experimentCode; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public Long getSplitManifestId() { return splitManifestId; }
    public void setSplitManifestId(Long splitManifestId) { this.splitManifestId = splitManifestId; }
    public String getConfigJson() { return configJson; }
    public void setConfigJson(String configJson) { this.configJson = configJson; }
    public String getGitCommitSha() { return gitCommitSha; }
    public void setGitCommitSha(String gitCommitSha) { this.gitCommitSha = gitCommitSha; }
    public String getSummaryJson() { return summaryJson; }
    public void setSummaryJson(String summaryJson) { this.summaryJson = summaryJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
