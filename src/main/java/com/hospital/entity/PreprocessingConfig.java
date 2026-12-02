package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "preprocessing_configs")
public class PreprocessingConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "config_code", nullable = false, unique = true, length = 64)
    private String configCode;

    @Column(name = "exclude_base_fluids", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean excludeBaseFluids = true;

    @Column(name = "temporal_window_days", nullable = false)
    private Integer temporalWindowDays = 1;

    @Column(name = "temporal_max_span_days", nullable = false)
    private Integer temporalMaxSpanDays = 30;

    @Column(name = "deduplicate_same_day", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean deduplicateSameDay = true;

    @Column(name = "normalization_rules_version", nullable = false, length = 32)
    private String normalizationRulesVersion = "v2.0";

    @Column(name = "train_ratio", nullable = false)
    private Double trainRatio = 0.70;

    @Column(name = "val_ratio", nullable = false)
    private Double valRatio = 0.15;

    @Column(name = "test_ratio", nullable = false)
    private Double testRatio = 0.15;

    @Column(name = "random_seed", nullable = false)
    private Long randomSeed = 42L;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigCode() { return configCode; }
    public void setConfigCode(String configCode) { this.configCode = configCode; }
    public Boolean getExcludeBaseFluids() { return excludeBaseFluids; }
    public void setExcludeBaseFluids(Boolean excludeBaseFluids) { this.excludeBaseFluids = excludeBaseFluids; }
    public Integer getTemporalWindowDays() { return temporalWindowDays; }
    public void setTemporalWindowDays(Integer temporalWindowDays) { this.temporalWindowDays = temporalWindowDays; }
    public Integer getTemporalMaxSpanDays() { return temporalMaxSpanDays; }
    public void setTemporalMaxSpanDays(Integer temporalMaxSpanDays) { this.temporalMaxSpanDays = temporalMaxSpanDays; }
    public Boolean getDeduplicateSameDay() { return deduplicateSameDay; }
    public void setDeduplicateSameDay(Boolean deduplicateSameDay) { this.deduplicateSameDay = deduplicateSameDay; }
    public String getNormalizationRulesVersion() { return normalizationRulesVersion; }
    public void setNormalizationRulesVersion(String normalizationRulesVersion) { this.normalizationRulesVersion = normalizationRulesVersion; }
    public Double getTrainRatio() { return trainRatio; }
    public void setTrainRatio(Double trainRatio) { this.trainRatio = trainRatio; }
    public Double getValRatio() { return valRatio; }
    public void setValRatio(Double valRatio) { this.valRatio = valRatio; }
    public Double getTestRatio() { return testRatio; }
    public void setTestRatio(Double testRatio) { this.testRatio = testRatio; }
    public Long getRandomSeed() { return randomSeed; }
    public void setRandomSeed(Long randomSeed) { this.randomSeed = randomSeed; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
