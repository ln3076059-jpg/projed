package com.hospital.datamining;

import com.hospital.datamining.algorithm.*;
import com.hospital.datamining.algorithm.apriori.AprioriAlgorithm;
import com.hospital.datamining.algorithm.fpgrowth.FPGrowthAlgorithm;
import com.hospital.datamining.evaluation.ModelEvaluationService;
import com.hospital.datamining.preprocessing.DataPreprocessingService;
import com.hospital.entity.AssociationRuleEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BruteForceAndStatisticalRigorTest {

    @Autowired private DataPreprocessingService preprocessingService;
    @Autowired private ModelEvaluationService evaluationService;

    private final AprioriAlgorithm apriori = new AprioriAlgorithm();
    private final FPGrowthAlgorithm fpGrowth = new FPGrowthAlgorithm();
    private final AssociationRuleGenerator ruleGen = new AssociationRuleGenerator();

    @Test
    void testRandomizedEquivalenceAgainstBruteForceOracle() {
        Random rng = new Random(12345L);
        List<String> universe = List.of("A", "B", "C", "D", "E", "F", "G");

        for (int trial = 0; trial < 25; trial++) {
            int txCount = 8 + rng.nextInt(15);
            List<Transaction> txs = new ArrayList<>();
            for (int t = 0; t < txCount; t++) {
                int len = rng.nextInt(5);
                List<String> items = new ArrayList<>();
                for (int j = 0; j < len; j++) {
                    items.add(universe.get(rng.nextInt(universe.size())));
                }
                txs.add(new Transaction("T-" + trial + "-" + t, items));
            }

            double minSup = List.of(0.15, 0.25, 0.35).get(trial % 3);
            double minConf = List.of(0.30, 0.50, 0.70).get((trial / 3) % 3);
            double minLift = 1.0;
            MiningConfig cfg = new MiningConfig(minSup, minConf, minLift, 2, 3);

            MiningResult apRes = apriori.mine(txs, cfg);
            MiningResult fpRes = fpGrowth.mine(txs, cfg);
            MiningResult bfRes = bruteForceOracle(txs, cfg);

            Map<String, Long> bfMap = bfRes.getFrequentItemsets().stream()
                    .collect(Collectors.toMap(Itemset::getKey, Itemset::getSupportCount));
            Map<String, Long> apMap = apRes.getFrequentItemsets().stream()
                    .collect(Collectors.toMap(Itemset::getKey, Itemset::getSupportCount));
            Map<String, Long> fpMap = fpRes.getFrequentItemsets().stream()
                    .collect(Collectors.toMap(Itemset::getKey, Itemset::getSupportCount));

            assertEquals(bfMap, apMap, "Apriori must match brute force on trial " + trial);
            assertEquals(bfMap, fpMap, "FP-Growth must match brute force on trial " + trial);

            Set<String> bfRules = bfRes.getRules().stream()
                    .map(r -> r.getAntecedentKey() + "->" + r.getConsequentKey() + ":" + r.getSupportCount())
                    .collect(Collectors.toSet());
            Set<String> apRules = apRes.getRules().stream()
                    .map(r -> r.getAntecedentKey() + "->" + r.getConsequentKey() + ":" + r.getSupportCount())
                    .collect(Collectors.toSet());
            Set<String> fpRules = fpRes.getRules().stream()
                    .map(r -> r.getAntecedentKey() + "->" + r.getConsequentKey() + ":" + r.getSupportCount())
                    .collect(Collectors.toSet());

            assertEquals(bfRules, apRules, "Apriori rules must match brute force on trial " + trial);
            assertEquals(bfRules, fpRules, "FP-Growth rules must match brute force on trial " + trial);
        }
    }

    private MiningResult bruteForceOracle(List<Transaction> txs, MiningConfig cfg) {
        long n = txs.size();
        long minCount = cfg.resolveMinRequiredCount(n);
        Set<String> allItems = new TreeSet<>();
        for (Transaction tx : txs) allItems.addAll(tx.getItems());
        List<String> itemList = new ArrayList<>(allItems);

        List<Itemset> freq = new ArrayList<>();
        int m = itemList.size();
        int maxSize = Math.min(cfg.getMaxItemsetSize(), m);
        enumerateSubsets(itemList, 0, new TreeSet<>(), maxSize, txs, minCount, n, freq);
        Collections.sort(freq);
        List<AssociationRule> rules = ruleGen.generateRules(freq, n, cfg);
        return new MiningResult("ORACLE", n, freq, rules, 0, 0, 0, 0);
    }

    private void enumerateSubsets(
            List<String> items, int idx, SortedSet<String> cur, int maxSize,
            List<Transaction> txs, long minCount, long n, List<Itemset> out) {
        if (!cur.isEmpty()) {
            long cnt = 0;
            for (Transaction tx : txs) {
                if (tx.getItems().containsAll(cur)) cnt++;
            }
            if (cnt >= minCount) {
                out.add(new Itemset(cur, cnt, RuleMetricsCalculator.support(cnt, n)));
            }
        }
        if (cur.size() >= maxSize) return;
        for (int i = idx; i < items.size(); i++) {
            SortedSet<String> next = new TreeSet<>(cur);
            next.add(items.get(i));
            enumerateSubsets(items, i + 1, next, maxSize, txs, minCount, n, out);
        }
    }

    @Test
    void testRuleMetricsCalculatorZeroDenominatorAndInfinityHandling() {
        assertTrue(Double.isNaN(RuleMetricsCalculator.confidence(1, 0)));
        assertTrue(Double.isNaN(RuleMetricsCalculator.lift(0.1, 0.0, 0.5)));
        assertTrue(Double.isNaN(RuleMetricsCalculator.lift(0.1, 0.5, 0.0)));
        assertNull(RuleMetricsCalculator.toNullableFinite(Double.NaN));
        assertNull(RuleMetricsCalculator.toNullableFinite(Double.POSITIVE_INFINITY));
        assertTrue(Double.isInfinite(RuleMetricsCalculator.conviction(0.5, 1.0)));
        assertEquals(RuleMetricsCalculator.MAX_FINITE_CONVICTION, RuleMetricsCalculator.toDbFiniteConviction(Double.POSITIVE_INFINITY));
    }

    @Test
    void testNormalizationPreservesNfInsideDrugWords() {
        assertEquals("INFLUENZA", preprocessingService.normalizeDrugName("Influenza"));
        assertEquals("INTERFERON ALFA", preprocessingService.normalizeDrugName("Interferon Alfa"));
        assertEquals("SULFANILAMIDE", preprocessingService.normalizeDrugName("Sulfanilamide"));
        assertEquals("ASPIRIN", preprocessingService.normalizeDrugName("Aspirin *NF*"));
        assertEquals("HEPARIN", preprocessingService.normalizeDrugName("Heparin NF,"));
        assertEquals("ASPIRIN", preprocessingService.normalizeDrugName("Acetylsalicylic Acid"));
    }

    @Test
    void testMedianLiftDoesNotLeakTrainLiftWhenEvalLiftUndefinedOrZero() {
        AssociationRuleEntity r1 = new AssociationRuleEntity();
        r1.setLift(4.2); // Train lift
        r1.setValidationLift(null);
        r1.setTestLift(null);

        AssociationRuleEntity r2 = new AssociationRuleEntity();
        r2.setLift(3.8);
        r2.setValidationLift(0.0);
        r2.setTestLift(0.0);

        assertEquals(0.0, evaluationService.computeMedianLift(List.of(r1, r2), "VALIDATION"), 1e-9);
        assertEquals(0.0, evaluationService.computeMedianLift(List.of(r1, r2), "TEST"), 1e-9);

        r2.setValidationLift(1.75);
        assertEquals(1.75, evaluationService.computeMedianLift(List.of(r1, r2), "VALIDATION"), 1e-9);
    }
}
