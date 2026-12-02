package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "evaluation_results")
public class EvaluationResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mining_run_id", nullable = false)
    private Long miningRunId;

    @Column(name = "eval_scope", nullable = false, length = 24)
    private String evalScope;

    @Column(name = "k_value", nullable = false)
    private Integer kValue;

    @Column(name = "precision_at_k", nullable = false)
    private Double precisionAtK;

    @Column(name = "recall_at_k", nullable = false)
    private Double recallAtK;

    @Column(name = "hit_rate_at_k", nullable = false)
    private Double hitRateAtK;

    @Column(name = "f1_at_k", nullable = false)
    private Double f1AtK;

    @Column(nullable = false)
    private Double coverage;

    @Column(name = "rule_retention_rate", nullable = false)
    private Double ruleRetentionRate = 0.0;

    @Column(name = "median_lift", nullable = false)
    private Double medianLift = 0.0;

    @Column(name = "baseline_pop_precision", nullable = false)
    private Double baselinePopPrecision = 0.0;

    @Column(name = "baseline_cooc_precision", nullable = false)
    private Double baselineCoocPrecision = 0.0;

    @Column(name = "evaluated_transactions", nullable = false)
    private Integer evaluatedTransactions = 0;

    @Column(name = "evaluated_at", nullable = false)
    private LocalDateTime evaluatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMiningRunId() { return miningRunId; }
    public void setMiningRunId(Long miningRunId) { this.miningRunId = miningRunId; }
    public String getEvalScope() { return evalScope; }
    public void setEvalScope(String evalScope) { this.evalScope = evalScope; }
    public Integer getKValue() { return kValue; }
    public void setKValue(Integer kValue) { this.kValue = kValue; }
    public Double getPrecisionAtK() { return precisionAtK; }
    public void setPrecisionAtK(Double precisionAtK) { this.precisionAtK = precisionAtK; }
    public Double getRecallAtK() { return recallAtK; }
    public void setRecallAtK(Double recallAtK) { this.recallAtK = recallAtK; }
    public Double getHitRateAtK() { return hitRateAtK; }
    public void setHitRateAtK(Double hitRateAtK) { this.hitRateAtK = hitRateAtK; }
    public Double getF1AtK() { return f1AtK; }
    public void setF1AtK(Double f1AtK) { this.f1AtK = f1AtK; }
    public Double getCoverage() { return coverage; }
    public void setCoverage(Double coverage) { this.coverage = coverage; }
    public Double getRuleRetentionRate() { return ruleRetentionRate; }
    public void setRuleRetentionRate(Double ruleRetentionRate) { this.ruleRetentionRate = ruleRetentionRate; }
    public Double getMedianLift() { return medianLift; }
    public void setMedianLift(Double medianLift) { this.medianLift = medianLift; }
    public Double getBaselinePopPrecision() { return baselinePopPrecision; }
    public void setBaselinePopPrecision(Double baselinePopPrecision) { this.baselinePopPrecision = baselinePopPrecision; }
    public Double getBaselineCoocPrecision() { return baselineCoocPrecision; }
    public void setBaselineCoocPrecision(Double baselineCoocPrecision) { this.baselineCoocPrecision = baselineCoocPrecision; }
    public Integer getEvaluatedTransactions() { return evaluatedTransactions; }
    public void setEvaluatedTransactions(Integer evaluatedTransactions) { this.evaluatedTransactions = evaluatedTransactions; }
    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}
