package com.hospital.datamining.algorithm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Module sinh và lọc luật kết hợp dùng chung cho cả Apriori và FP-Growth
 * để đảm bảo kết quả so sánh công bằng và nhất quán.
 */
public class AssociationRuleGenerator {

    public List<AssociationRule> generateRules(
            List<Itemset> frequentItemsets,
            long totalTransactions,
            MiningConfig config) {
        if (frequentItemsets == null || frequentItemsets.isEmpty() || totalTransactions <= 0) {
            return Collections.emptyList();
        }

        Map<SortedSet<String>, Long> supportCountMap = new HashMap<>();
        for (Itemset itemset : frequentItemsets) {
            supportCountMap.put(itemset.getItems(), itemset.getSupportCount());
        }

        long minRuleCount = config.resolveMinRequiredCount(totalTransactions);
        List<AssociationRule> rules = new ArrayList<>();

        for (Itemset itemset : frequentItemsets) {
            if (itemset.size() < 2) {
                continue;
            }
            List<String> items = new ArrayList<>(itemset.getItems());
            long countAB = itemset.getSupportCount();
            if (countAB < minRuleCount) {
                continue;
            }
            double supportAB = RuleMetricsCalculator.support(countAB, totalTransactions);

            // Sinh mọi tập con thực sự khác rỗng Antecedent (1 .. 2^k - 2)
            int n = items.size();
            int totalMasks = (1 << n) - 1;
            for (int mask = 1; mask < totalMasks; mask++) {
                SortedSet<String> antecedent = new TreeSet<>();
                SortedSet<String> consequent = new TreeSet<>();
                for (int i = 0; i < n; i++) {
                    if ((mask & (1 << i)) != 0) {
                        antecedent.add(items.get(i));
                    } else {
                        consequent.add(items.get(i));
                    }
                }

                Long countA = supportCountMap.get(antecedent);
                Long countB = supportCountMap.get(consequent);
                if (countA == null || countB == null || countA <= 0 || countB <= 0) {
                    continue;
                }

                double supportA = RuleMetricsCalculator.support(countA, totalTransactions);
                double supportB = RuleMetricsCalculator.support(countB, totalTransactions);
                double confidence = RuleMetricsCalculator.confidence(countAB, countA);
                double lift = RuleMetricsCalculator.lift(supportAB, supportA, supportB);

                if (confidence + 1e-12 >= config.getMinConfidence()
                        && lift + 1e-12 >= config.getMinLift()) {
                    double leverage = RuleMetricsCalculator.leverage(supportAB, supportA, supportB);
                    double conviction = RuleMetricsCalculator.conviction(supportB, confidence);
                    rules.add(new AssociationRule(
                            antecedent,
                            consequent,
                            countAB,
                            supportAB,
                            confidence,
                            lift,
                            leverage,
                            conviction
                    ));
                }
            }
        }

        Collections.sort(rules);
        return rules;
    }

    public static boolean containsAll(Set<String> container, Set<String> subset) {
        return container.containsAll(subset);
    }
}
