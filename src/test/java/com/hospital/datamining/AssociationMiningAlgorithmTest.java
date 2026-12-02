package com.hospital.datamining;

import com.hospital.datamining.algorithm.*;
import com.hospital.datamining.algorithm.apriori.AprioriAlgorithm;
import com.hospital.datamining.algorithm.apriori.CandidateGenerator;
import com.hospital.datamining.algorithm.fpgrowth.FPGrowthAlgorithm;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class AssociationMiningAlgorithmTest {

    private final AprioriAlgorithm apriori = new AprioriAlgorithm();
    private final FPGrowthAlgorithm fpGrowth = new FPGrowthAlgorithm();

    private List<Transaction> sampleDataset() {
        return List.of(
                new Transaction("T001", List.of("D001", "D002", "D003")),
                new Transaction("T002", List.of("D001", "D002")),
                new Transaction("T003", List.of("D002", "D004")),
                new Transaction("T004", List.of("D001", "D003")),
                new Transaction("T005", List.of("D001", "D002", "D004"))
        );
    }

    @Test
    void testManualCalculationsAndAprioriVsFpGrowthEquivalence() {
        MiningConfig config = new MiningConfig(0.40, 0.50, 1.0, 2, 3);
        MiningResult resA = apriori.mine(sampleDataset(), config);
        MiningResult resF = fpGrowth.mine(sampleDataset(), config);

        assertEquals(5L, resA.getTotalTransactions());
        assertEquals(resA.getFrequentItemsets().size(), resF.getFrequentItemsets().size());
        assertEquals(resA.getRules().size(), resF.getRules().size());

        Map<String, Long> mapA = resA.getFrequentItemsets().stream()
                .collect(Collectors.toMap(Itemset::getKey, Itemset::getSupportCount));
        Map<String, Long> mapF = resF.getFrequentItemsets().stream()
                .collect(Collectors.toMap(Itemset::getKey, Itemset::getSupportCount));
        assertEquals(mapA, mapF);

        // Kiểm chứng tính thủ công: D001 xuất hiện 4/5 = 0.8; D002 xuất hiện 4/5 = 0.8; {D001, D002} = 3/5 = 0.6
        assertEquals(4L, mapA.get("D001"));
        assertEquals(4L, mapA.get("D002"));
        assertEquals(3L, mapA.get("D001|D002"));
        assertEquals(2L, mapA.get("D001|D003"));
        assertEquals(2L, mapA.get("D002|D004"));

        // Kiểm chứng luật D003 -> D001: Support=2/5=0.4, Confidence=2/2=1.0, Lift=0.4/(0.4*0.8)=1.25
        AssociationRule ruleD3ToD1 = resA.getRules().stream()
                .filter(r -> r.getAntecedentKey().equals("D003") && r.getConsequentKey().equals("D001"))
                .findFirst().orElseThrow();
        assertEquals(0.4, ruleD3ToD1.getSupport(), 1e-6);
        assertEquals(1.0, ruleD3ToD1.getConfidence(), 1e-6);
        assertEquals(1.25, ruleD3ToD1.getLift(), 1e-6);

        // So khớp toàn bộ danh sách luật giữa Apriori và FP-Growth
        Set<String> rulesA = resA.getRules().stream()
                .map(r -> r.getAntecedentKey() + "->" + r.getConsequentKey() + ":" + r.getSupportCount())
                .collect(Collectors.toSet());
        Set<String> rulesF = resF.getRules().stream()
                .map(r -> r.getAntecedentKey() + "->" + r.getConsequentKey() + ":" + r.getSupportCount())
                .collect(Collectors.toSet());
        assertEquals(rulesA, rulesF);
    }

    @Test
    void testEdgeCasesEmptyDuplicateAndBoundaryThreshold() {
        // 1. Tập giao dịch rỗng
        MiningConfig config = new MiningConfig(0.30, 0.50, 1.0, 1, 3);
        MiningResult emptyRes = apriori.mine(Collections.emptyList(), config);
        assertTrue(emptyRes.getFrequentItemsets().isEmpty());
        assertTrue(emptyRes.getRules().isEmpty());

        // 2. Giao dịch có item trùng, giao dịch rỗng và ngưỡng Support đúng biên 3/10 = 0.30
        List<Transaction> txs = new ArrayList<>();
        txs.add(new Transaction("T1", List.of("A", "A", "B")));
        txs.add(new Transaction("T2", List.of("A", "B")));
        txs.add(new Transaction("T3", List.of("A", "B", "C")));
        txs.add(new Transaction("T4", Collections.emptyList()));
        for (int i = 5; i <= 10; i++) {
            txs.add(new Transaction("T" + i, List.of("X" + i)));
        }

        MiningResult boundaryA = apriori.mine(txs, config);
        MiningResult boundaryF = fpGrowth.mine(txs, config);

        assertEquals(10L, boundaryA.getTotalTransactions());
        // {A, B} có count = 3 (support = 0.30 đúng bằng minSupport = 0.30)
        assertTrue(boundaryA.getFrequentItemsets().stream().anyMatch(i -> i.getKey().equals("A|B") && i.getSupportCount() == 3));
        assertEquals(
                boundaryA.getFrequentItemsets().stream().map(Itemset::getKey).collect(Collectors.toSet()),
                boundaryF.getFrequentItemsets().stream().map(Itemset::getKey).collect(Collectors.toSet())
        );

        // 3. Trường hợp không có luật nào đạt ngưỡng Confidence quá cao
        MiningConfig strictConfig = new MiningConfig(0.99, 0.99, 2.0, 2, 3);
        MiningResult noRuleRes = fpGrowth.mine(txs, strictConfig);
        assertTrue(noRuleRes.getRules().isEmpty());
    }

    @Test
    void testCandidateGeneratorPruning() {
        CandidateGenerator cg = new CandidateGenerator();
        SortedSet<String> ab = new TreeSet<>(List.of("A", "B"));
        SortedSet<String> ac = new TreeSet<>(List.of("A", "C"));
        SortedSet<String> bc = new TreeSet<>(List.of("B", "C"));
        SortedSet<String> ad = new TreeSet<>(List.of("A", "D"));

        // Chỉ {A,B,C} có đủ các tập con {A,B},{A,C},{B,C}; {A,B,D} thiếu {B,D} nên phải bị tỉa
        List<SortedSet<String>> c3 = cg.generateCandidates(List.of(ab, ac, ad, bc), 3);
        assertEquals(1, c3.size());
        assertEquals(new TreeSet<>(List.of("A", "B", "C")), c3.get(0));
    }
}
