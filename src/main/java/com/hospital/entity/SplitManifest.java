package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "split_manifests")
public class SplitManifest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "manifest_code", nullable = false, unique = true, length = 64)
    private String manifestCode;

    @Column(name = "preprocessing_run_id", nullable = false)
    private Long preprocessingRunId;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "group_by_column", nullable = false, length = 64)
    private String groupByColumn = "subject_id";

    @Column(name = "random_seed", nullable = false)
    private Long randomSeed = 42L;

    @Column(name = "train_patients", nullable = false)
    private Long trainPatients = 0L;

    @Column(name = "val_patients", nullable = false)
    private Long valPatients = 0L;

    @Column(name = "test_patients", nullable = false)
    private Long testPatients = 0L;

    @Column(name = "train_transactions", nullable = false)
    private Long trainTransactions = 0L;

    @Column(name = "val_transactions", nullable = false)
    private Long valTransactions = 0L;

    @Column(name = "test_transactions", nullable = false)
    private Long testTransactions = 0L;

    @Column(name = "disjoint_verified", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean disjointVerified = true;

    @Column(name = "patient_assignments_json", columnDefinition = "TEXT")
    private String patientAssignmentsJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getManifestCode() { return manifestCode; }
    public void setManifestCode(String manifestCode) { this.manifestCode = manifestCode; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public String getGroupByColumn() { return groupByColumn; }
    public void setGroupByColumn(String groupByColumn) { this.groupByColumn = groupByColumn; }
    public Long getRandomSeed() { return randomSeed; }
    public void setRandomSeed(Long randomSeed) { this.randomSeed = randomSeed; }
    public Long getTrainPatients() { return trainPatients; }
    public void setTrainPatients(Long trainPatients) { this.trainPatients = trainPatients; }
    public Long getValPatients() { return valPatients; }
    public void setValPatients(Long valPatients) { this.valPatients = valPatients; }
    public Long getTestPatients() { return testPatients; }
    public void setTestPatients(Long testPatients) { this.testPatients = testPatients; }
    public Long getTrainTransactions() { return trainTransactions; }
    public void setTrainTransactions(Long trainTransactions) { this.trainTransactions = trainTransactions; }
    public Long getValTransactions() { return valTransactions; }
    public void setValTransactions(Long valTransactions) { this.valTransactions = valTransactions; }
    public Long getTestTransactions() { return testTransactions; }
    public void setTestTransactions(Long testTransactions) { this.testTransactions = testTransactions; }
    public Boolean getDisjointVerified() { return disjointVerified; }
    public void setDisjointVerified(Boolean disjointVerified) { this.disjointVerified = disjointVerified; }
    public String getPatientAssignmentsJson() { return patientAssignmentsJson; }
    public void setPatientAssignmentsJson(String patientAssignmentsJson) { this.patientAssignmentsJson = patientAssignmentsJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
