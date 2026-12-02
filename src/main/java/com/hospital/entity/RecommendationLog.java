package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "recommendation_logs")
public class RecommendationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_version_id")
    private Long modelVersionId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "input_drugs", nullable = false, columnDefinition = "TEXT")
    private String inputDrugs;

    @Column(name = "matched_rule_count", nullable = false)
    private Integer matchedRuleCount = 0;

    @Column(name = "returned_drugs", columnDefinition = "TEXT")
    private String returnedDrugs;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getModelVersionId() { return modelVersionId; }
    public void setModelVersionId(Long modelVersionId) { this.modelVersionId = modelVersionId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getInputDrugs() { return inputDrugs; }
    public void setInputDrugs(String inputDrugs) { this.inputDrugs = inputDrugs; }
    public Integer getMatchedRuleCount() { return matchedRuleCount; }
    public void setMatchedRuleCount(Integer matchedRuleCount) { this.matchedRuleCount = matchedRuleCount; }
    public String getReturnedDrugs() { return returnedDrugs; }
    public void setReturnedDrugs(String returnedDrugs) { this.returnedDrugs = returnedDrugs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
