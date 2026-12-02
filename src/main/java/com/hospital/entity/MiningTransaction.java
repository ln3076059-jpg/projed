package com.hospital.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "mining_transactions")
public class MiningTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "preprocessing_run_id")
    private Long preprocessingRunId;

    @Column(name = "split_manifest_id")
    private Long splitManifestId;

    @Column(name = "transaction_code", nullable = false, length = 80)
    private String transactionCode;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "hadm_id", nullable = false)
    private Long hadmId;

    @Column(name = "transaction_method", nullable = false, length = 32)
    private String transactionMethod;

    @Column(name = "split_set", nullable = false, length = 16)
    private String splitSet;

    @Column(name = "item_count", nullable = false)
    private Integer itemCount = 0;

    @Column(name = "window_date")
    private LocalDate windowDate;

    @JsonIgnore
    @OneToMany(mappedBy = "transaction", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MiningTransactionItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public Long getSplitManifestId() { return splitManifestId; }
    public void setSplitManifestId(Long splitManifestId) { this.splitManifestId = splitManifestId; }
    public String getTransactionCode() { return transactionCode; }
    public void setTransactionCode(String transactionCode) { this.transactionCode = transactionCode; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public Long getHadmId() { return hadmId; }
    public void setHadmId(Long hadmId) { this.hadmId = hadmId; }
    public String getTransactionMethod() { return transactionMethod; }
    public void setTransactionMethod(String transactionMethod) { this.transactionMethod = transactionMethod; }
    public String getSplitSet() { return splitSet; }
    public void setSplitSet(String splitSet) { this.splitSet = splitSet; }
    public Integer getItemCount() { return itemCount; }
    public void setItemCount(Integer itemCount) { this.itemCount = itemCount; }
    public LocalDate getWindowDate() { return windowDate; }
    public void setWindowDate(LocalDate windowDate) { this.windowDate = windowDate; }
    public List<MiningTransactionItem> getItems() { return items; }
    public void setItems(List<MiningTransactionItem> items) { this.items = items; }
}
