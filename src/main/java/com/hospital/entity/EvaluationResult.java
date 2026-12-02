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

    @Column(name = "macro_f1_at_k", nullable = false)
    private Double macroF1AtK = 0.0;

    @Column(name = "micro_f1_at_k", nullable = false)
    private Double microF1AtK = 0.0;

    @Column(nullable = false)
    private Double mrr = 0.0;

    @Column(name = "ndcg_at_k", nullable = false)
    private Double ndcgAtK = 0.0;

    @Column(name = "query_coverage", nullable = false)
    private Double queryCoverage = 0.0;

    @Column(name = "item_coverage", nullable = false)
    private Double itemCoverage = 0.0;

    @Column(name = "strict_retention_rate", nullable = false)
    private Double strictRetentionRate = 0.0;

    @Column(name = "relaxed_retention_rate", nullable = false)
    private Double relaxedRetentionRate = 0.0;

    @Column(name = "positive_retention_rate", nullable = false)
    private Double positiveRetentionRate = 0.0;

    @Column(name = "insufficient_evidence_rate", nullable = false)
    private Double insufficientEvidenceRate = 0.0;

    @Column(name = "baseline_jaccard_precision", nullable = false)
    private Double baselineJaccardPrecision = 0.0;

    @Column(name = "baseline_cond_prob_precision", nullable = false)
    private Double baselineCondProbPrecision = 0.0;

    @Column(name = "baseline_cosine_precision", nullable = false)
    private Double baselineCosinePrecision = 0.0;

    @Column(name = "hide_ratio", nullable = false)
    private Double hideRatio = 0.30;

    @Column(name = "ranking_strategy", nullable = false, length = 64)
    private String rankingStrategy = "LIFT_X_CONF";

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
    public Double getMacroF1AtK() { return macroF1AtK; }
    public void setMacroF1AtK(Double macroF1AtK) { this.macroF1AtK = macroF1AtK; }
    public Double getMicroF1AtK() { return microF1AtK; }
    public void setMicroF1AtK(Double microF1AtK) { this.microF1AtK = microF1AtK; }
    public Double getMrr() { return mrr; }
    public void setMrr(Double mrr) { this.mrr = mrr; }
    public Double getNdcgAtK() { return ndcgAtK; }
    public void setNdcgAtK(Double ndcgAtK) { this.ndcgAtK = ndcgAtK; }
    public Double getQueryCoverage() { return queryCoverage; }
    public void setQueryCoverage(Double queryCoverage) { this.queryCoverage = queryCoverage; }
    public Double getItemCoverage() { return itemCoverage; }
    public void setItemCoverage(Double itemCoverage) { this.itemCoverage = itemCoverage; }
    public Double getStrictRetentionRate() { return strictRetentionRate; }
    public void setStrictRetentionRate(Double strictRetentionRate) { this.strictRetentionRate = strictRetentionRate; }
    public Double getRelaxedRetentionRate() { return relaxedRetentionRate; }
    public void setRelaxedRetentionRate(Double relaxedRetentionRate) { this.relaxedRetentionRate = relaxedRetentionRate; }
    public Double getPositiveRetentionRate() { return positiveRetentionRate; }
    public void setPositiveRetentionRate(Double positiveRetentionRate) { this.positiveRetentionRate = positiveRetentionRate; }
    public Double getInsufficientEvidenceRate() { return insufficientEvidenceRate; }
    public void setInsufficientEvidenceRate(Double insufficientEvidenceRate) { this.insufficientEvidenceRate = insufficientEvidenceRate; }
    public Double getBaselineJaccardPrecision() { return baselineJaccardPrecision; }
    public void setBaselineJaccardPrecision(Double baselineJaccardPrecision) { this.baselineJaccardPrecision = baselineJaccardPrecision; }
    public Double getBaselineCondProbPrecision() { return baselineCondProbPrecision; }
    public void setBaselineCondProbPrecision(Double baselineCondProbPrecision) { this.baselineCondProbPrecision = baselineCondProbPrecision; }
    public Double getBaselineCosinePrecision() { return baselineCosinePrecision; }
    public void setBaselineCosinePrecision(Double baselineCosinePrecision) { this.baselineCosinePrecision = baselineCosinePrecision; }
    public Double getHideRatio() { return hideRatio; }
    public void setHideRatio(Double hideRatio) { this.hideRatio = hideRatio; }
    public String getRankingStrategy() { return rankingStrategy; }
    public void setRankingStrategy(String rankingStrategy) { this.rankingStrategy = rankingStrategy; }
    public Integer getEvaluatedTransactions() { return evaluatedTransactions; }
    public void setEvaluatedTransactions(Integer evaluatedTransactions) { this.evaluatedTransactions = evaluatedTransactions; }
    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}
