package com.hospital.datamining.algorithm;

import java.util.Collections;
import java.util.List;

/**
 * Kết quả trả về của một thuật toán khai phá luật kết hợp.
 */
public class MiningResult {
    private final String algorithmName;
    private final long totalTransactions;
    private final List<Itemset> frequentItemsets;
    private final List<AssociationRule> rules;
    private final long itemsetMiningMs;
    private final long ruleGenMs;
    private final long executionTimeMs;
    private final long memoryUsedBytes;

    public MiningResult(
            String algorithmName,
            long totalTransactions,
            List<Itemset> frequentItemsets,
            List<AssociationRule> rules,
            long itemsetMiningMs,
            long ruleGenMs,
            long executionTimeMs,
            long memoryUsedBytes) {
        this.algorithmName = algorithmName;
        this.totalTransactions = totalTransactions;
        this.frequentItemsets = frequentItemsets == null ? Collections.emptyList() : Collections.unmodifiableList(frequentItemsets);
        this.rules = rules == null ? Collections.emptyList() : Collections.unmodifiableList(rules);
        this.itemsetMiningMs = itemsetMiningMs;
        this.ruleGenMs = ruleGenMs;
        this.executionTimeMs = executionTimeMs;
        this.memoryUsedBytes = Math.max(0L, memoryUsedBytes);
    }

    public String getAlgorithmName() {
        return algorithmName;
    }

    public long getTotalTransactions() {
        return totalTransactions;
    }

    public List<Itemset> getFrequentItemsets() {
        return frequentItemsets;
    }

    public List<AssociationRule> getRules() {
        return rules;
    }

    public long getItemsetMiningMs() {
        return itemsetMiningMs;
    }

    public long getRuleGenMs() {
        return ruleGenMs;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public long getMemoryUsedBytes() {
        return memoryUsedBytes;
    }
}
