package com.hospital.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "association_rules")
public class AssociationRuleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mining_run_id", nullable = false)
    private Long miningRunId;

    @Column(name = "antecedent_key", nullable = false, length = 191)
    private String antecedentKey;

    @Column(name = "consequent_key", nullable = false, length = 191)
    private String consequentKey;

    @Column(name = "antecedent_names", nullable = false, length = 500)
    private String antecedentNames;

    @Column(name = "consequent_names", nullable = false, length = 500)
    private String consequentNames;

    @Column(name = "antecedent_size", nullable = false)
    private Integer antecedentSize = 1;

    @Column(name = "consequent_size", nullable = false)
    private Integer consequentSize = 1;

    @Column(name = "support_count", nullable = false)
    private Long supportCount;

    @Column(nullable = false)
    private Double support;

    @Column(nullable = false)
    private Double confidence;

    @Column(nullable = false)
    private Double lift;

    @Column(nullable = false)
    private Double leverage;

    @Column(nullable = false)
    private Double conviction;

    @Column(name = "validation_support")
    private Double validationSupport;

    @Column(name = "validation_confidence")
    private Double validationConfidence;

    @Column(name = "validation_lift")
    private Double validationLift;

    @Column(name = "validation_support_count")
    private Long validationSupportCount;

    @Column(name = "test_support")
    private Double testSupport;

    @Column(name = "test_confidence")
    private Double testConfidence;

    @Column(name = "test_lift")
    private Double testLift;

    @Column(name = "test_support_count")
    private Long testSupportCount;

    @Column(name = "evidence_status", length = 64)
    private String evidenceStatus = "PENDING_EVALUATION";

    @Column(name = "validation_evidence_status", length = 64)
    private String validationEvidenceStatus = "PENDING_EVALUATION";

    @Column(name = "test_evidence_status", length = 64)
    private String testEvidenceStatus = "PENDING_EVALUATION";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @JsonIgnore
    @OneToMany(mappedBy = "rule", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AssociationRuleItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMiningRunId() { return miningRunId; }
    public void setMiningRunId(Long miningRunId) { this.miningRunId = miningRunId; }
    public String getAntecedentKey() { return antecedentKey; }
    public void setAntecedentKey(String antecedentKey) { this.antecedentKey = antecedentKey; }
    public String getConsequentKey() { return consequentKey; }
    public void setConsequentKey(String consequentKey) { this.consequentKey = consequentKey; }
    public String getAntecedentNames() { return antecedentNames; }
    public void setAntecedentNames(String antecedentNames) { this.antecedentNames = antecedentNames; }
    public String getConsequentNames() { return consequentNames; }
    public void setConsequentNames(String consequentNames) { this.consequentNames = consequentNames; }
    public Integer getAntecedentSize() { return antecedentSize; }
    public void setAntecedentSize(Integer antecedentSize) { this.antecedentSize = antecedentSize; }
    public Integer getConsequentSize() { return consequentSize; }
    public void setConsequentSize(Integer consequentSize) { this.consequentSize = consequentSize; }
    public Long getSupportCount() { return supportCount; }
    public void setSupportCount(Long supportCount) { this.supportCount = supportCount; }
    public Double getSupport() { return support; }
    public void setSupport(Double support) { this.support = support; }
    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }
    public Double getLift() { return lift; }
    public void setLift(Double lift) { this.lift = lift; }
    public Double getLeverage() { return leverage; }
    public void setLeverage(Double leverage) { this.leverage = leverage; }
    public Double getConviction() { return conviction; }
    public void setConviction(Double conviction) { this.conviction = conviction; }
    public Double getValidationSupport() { return validationSupport; }
    public void setValidationSupport(Double validationSupport) { this.validationSupport = validationSupport; }
    public Double getValidationConfidence() { return validationConfidence; }
    public void setValidationConfidence(Double validationConfidence) { this.validationConfidence = validationConfidence; }
    public Double getValidationLift() { return validationLift; }
    public void setValidationLift(Double validationLift) { this.validationLift = validationLift; }
    public Long getValidationSupportCount() { return validationSupportCount; }
    public void setValidationSupportCount(Long validationSupportCount) { this.validationSupportCount = validationSupportCount; }
    public Double getTestSupport() { return testSupport; }
    public void setTestSupport(Double testSupport) { this.testSupport = testSupport; }
    public Double getTestConfidence() { return testConfidence; }
    public void setTestConfidence(Double testConfidence) { this.testConfidence = testConfidence; }
    public Double getTestLift() { return testLift; }
    public void setTestLift(Double testLift) { this.testLift = testLift; }
    public Long getTestSupportCount() { return testSupportCount; }
    public void setTestSupportCount(Long testSupportCount) { this.testSupportCount = testSupportCount; }
    public String getEvidenceStatus() { return evidenceStatus; }
    public void setEvidenceStatus(String evidenceStatus) { this.evidenceStatus = evidenceStatus; }
    public String getValidationEvidenceStatus() { return validationEvidenceStatus; }
    public void setValidationEvidenceStatus(String validationEvidenceStatus) { this.validationEvidenceStatus = validationEvidenceStatus; }
    public String getTestEvidenceStatus() { return testEvidenceStatus; }
    public void setTestEvidenceStatus(String testEvidenceStatus) { this.testEvidenceStatus = testEvidenceStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<AssociationRuleItem> getItems() { return items; }
    public void setItems(List<AssociationRuleItem> items) { this.items = items; }
}
