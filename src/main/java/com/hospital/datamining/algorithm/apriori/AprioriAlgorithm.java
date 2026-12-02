package com.hospital.datamining.algorithm.apriori;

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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Thuật toán Apriori (Agrawal & Srikant, 1994) tự triển khai bằng Java.
 * Khai phá lần lượt L1 -> C2 -> L2 -> ... -> Lk đến maxItemsetSize,
 * sau đó sinh luật kết hợp qua module dùng chung AssociationRuleGenerator.
 */
public class AprioriAlgorithm implements AssociationMiningAlgorithm {

    private final CandidateGenerator candidateGenerator = new CandidateGenerator();
    private final SupportCalculator supportCalculator = new SupportCalculator();
    private final AssociationRuleGenerator ruleGenerator = new AssociationRuleGenerator();

    @Override
    public String getAlgorithmName() {
        return "APRIORI";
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
        List<Itemset> allFrequentItemsets = new ArrayList<>();

        // Bước 1: Sinh L1
        Map<String, Long> singleCounts = supportCalculator.countSingleItems(transactions);
        List<SortedSet<String>> currentFrequent = new ArrayList<>();
        List<Map.Entry<String, Long>> sortedSingles = new ArrayList<>(singleCounts.entrySet());
        sortedSingles.sort(Map.Entry.comparingByKey());

        for (Map.Entry<String, Long> entry : sortedSingles) {
            if (entry.getValue() >= minRequiredCount) {
                SortedSet<String> set = new TreeSet<>();
                set.add(entry.getKey());
                currentFrequent.add(set);
                allFrequentItemsets.add(new Itemset(set, entry.getValue(),
                        RuleMetricsCalculator.support(entry.getValue(), totalTransactions)));
            }
        }

        // Bước 2: Lặp sinh C_k và lọc L_k
        for (int k = 2; k <= maxItemsetSize && !currentFrequent.isEmpty(); k++) {
            currentFrequent.sort(Comparator.comparing(s -> String.join("|", s)));
            List<SortedSet<String>> candidates = candidateGenerator.generateCandidates(currentFrequent, k);
            if (candidates.isEmpty()) {
                break;
            }
            Map<SortedSet<String>, Long> candidateCounts = supportCalculator.countCandidates(transactions, candidates);
            List<SortedSet<String>> nextFrequent = new ArrayList<>();
            for (SortedSet<String> candidate : candidates) {
                long count = candidateCounts.getOrDefault(candidate, 0L);
                if (count >= minRequiredCount) {
                    nextFrequent.add(candidate);
                    allFrequentItemsets.add(new Itemset(candidate, count,
                            RuleMetricsCalculator.support(count, totalTransactions)));
                }
            }
            currentFrequent = nextFrequent;
        }

        Collections.sort(allFrequentItemsets);
        long itemsetMiningMs = Math.max(0L, (System.nanoTime() - startMiningNs) / 1_000_000L);

        // Bước 3: Sinh luật kết hợp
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
}
