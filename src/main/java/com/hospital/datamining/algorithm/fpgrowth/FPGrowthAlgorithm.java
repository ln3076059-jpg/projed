package com.hospital.datamining.algorithm.fpgrowth;

import com.hospital.datamining.algorithm.AssociationMiningAlgorithm;
import com.hospital.datamining.algorithm.AssociationRule;
import com.hospital.datamining.algorithm.AssociationRuleGenerator;
import com.hospital.datamining.algorithm.Itemset;
import com.hospital.datamining.algorithm.MiningConfig;
import com.hospital.datamining.algorithm.MiningResult;
import com.hospital.datamining.algorithm.RuleMetricsCalculator;
import com.hospital.datamining.algorithm.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Thuật toán FP-Growth (Han, Pei & Yin, 2000) tự triển khai bằng Java.
 * Khai phá tập phổ biến bằng cây tiền tố FP-Tree và Conditional FP-Tree
 * không cần sinh tập ứng viên C_k, sau đó dùng chung AssociationRuleGenerator.
 */
public class FPGrowthAlgorithm implements AssociationMiningAlgorithm {

    private final AssociationRuleGenerator ruleGenerator = new AssociationRuleGenerator();

    @Override
    public String getAlgorithmName() {
        return "FP_GROWTH";
    }

    @Override
    public MiningResult mine(List<Transaction> transactions, MiningConfig config) {
        long startTotalNs = System.nanoTime();
        Runtime runtime = Runtime.getRuntime();
        long memBefore = runtime.totalMemory() - runtime.freeMemory();

        if (transactions == null || transactions.isEmpty()) {
            return new MiningResult(getAlgorithmName(), 0L, Collections.emptyList(), Collections.emptyList(), 0L, 0L, 0L, 0L);
        }

        long totalTransactions = transactions.size();
        long minRequiredCount = config.resolveMinRequiredCount(totalTransactions);
        int maxItemsetSize = Math.max(1, config.getMaxItemsetSize());

        long startMiningNs = System.nanoTime();
        FPTree rootTree = FPTree.buildFromTransactions(transactions, minRequiredCount);
        List<Itemset> allFrequentItemsets = new ArrayList<>();

        if (!rootTree.isEmpty()) {
            mineTree(rootTree, Collections.emptyList(), minRequiredCount, maxItemsetSize, totalTransactions, allFrequentItemsets);
        }

        Collections.sort(allFrequentItemsets);
        long itemsetMiningMs = Math.max(0L, (System.nanoTime() - startMiningNs) / 1_000_000L);

        long startRuleNs = System.nanoTime();
        List<AssociationRule> rules = ruleGenerator.generateRules(allFrequentItemsets, totalTransactions, config);
        long ruleGenMs = Math.max(0L, (System.nanoTime() - startRuleNs) / 1_000_000L);

        long memAfter = runtime.totalMemory() - runtime.freeMemory();
        long executionTimeMs = Math.max(0L, (System.nanoTime() - startTotalNs) / 1_000_000L);

        return new MiningResult(
                getAlgorithmName(),
                totalTransactions,
                allFrequentItemsets,
                rules,
                itemsetMiningMs,
                ruleGenMs,
                executionTimeMs,
                Math.max(0L, memAfter - memBefore)
        );
    }

    private void mineTree(
            FPTree tree,
            List<String> suffix,
            long minRequiredCount,
            int maxItemsetSize,
            long totalTransactions,
            List<Itemset> outItemsets) {
        for (HeaderTable.Entry entry : tree.getHeaderTable().getEntriesBottomUp()) {
            long supportCount = entry.getSupportCount();
            if (supportCount < minRequiredCount) {
                continue;
            }
            List<String> newPattern = new ArrayList<>(suffix.size() + 1);
            newPattern.addAll(suffix);
            newPattern.add(entry.getItem());

            outItemsets.add(new Itemset(
                    newPattern,
                    supportCount,
                    RuleMetricsCalculator.support(supportCount, totalTransactions)
            ));

            if (newPattern.size() < maxItemsetSize) {
                ConditionalPatternBase base = tree.extractConditionalPatternBase(entry.getItem());
                if (!base.isEmpty()) {
                    FPTree conditionalTree = FPTree.buildFromConditionalBase(base, minRequiredCount);
                    if (!conditionalTree.isEmpty()) {
                        mineTree(conditionalTree, newPattern, minRequiredCount, maxItemsetSize, totalTransactions, outItemsets);
                    }
                }
            }
        }
    }
}
