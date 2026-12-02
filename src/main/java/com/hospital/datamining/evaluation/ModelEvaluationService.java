package com.hospital.datamining.evaluation;

import com.hospital.datamining.algorithm.RuleMetricsCalculator;
import com.hospital.entity.*;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.hospital.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ModelEvaluationService {

    private static final List<Integer> K_VALUES = List.of(3, 5, 10);

    private final MiningRunRepository miningRunRepository;
    private final MiningTransactionRepository miningTransactionRepository;
    private final AssociationRuleRepository associationRuleRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final AuditLogService auditLogService;

    public ModelEvaluationService(
            MiningRunRepository miningRunRepository,
            MiningTransactionRepository miningTransactionRepository,
            AssociationRuleRepository associationRuleRepository,
            EvaluationResultRepository evaluationResultRepository,
            AuditLogService auditLogService) {
        this.miningRunRepository = miningRunRepository;
        this.miningTransactionRepository = miningTransactionRepository;
        this.associationRuleRepository = associationRuleRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public List<EvaluationResult> evaluateRun(Long miningRunId, String evalScope, String username) {
        MiningRun run = miningRunRepository.findById(miningRunId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lần chạy ID=" + miningRunId));
        if (!"COMPLETED".equals(run.getStatus())) {
            throw new BusinessValidationException("Chỉ đánh giá được lần chạy đã hoàn thành (COMPLETED).");
        }

        String scope = "TEST".equalsIgnoreCase(evalScope) ? "TEST" : "VALIDATION";
        List<MiningTransaction> evalTxs = miningTransactionRepository.findWithItemsByDatasetAndMethodAndSplit(
                run.getDatasetId(), run.getTransactionMethod(), scope);
        List<MiningTransaction> trainTxs = miningTransactionRepository.findWithItemsByDatasetAndMethodAndSplit(
                run.getDatasetId(), run.getTransactionMethod(), "TRAIN");

        if (evalTxs.isEmpty()) {
            throw new BusinessValidationException("Không có dữ liệu giao dịch cho tập " + scope);
        }

        List<AssociationRuleEntity> rules = associationRuleRepository.findByMiningRunIdWithItems(miningRunId);
        List<Set<String>> evalSets = evalTxs.stream()
                .map(tx -> tx.getItems().stream().map(MiningTransactionItem::getDrugCode).collect(java.util.stream.Collectors.toSet()))
                .toList();

        // 1. Đánh giá độ ổn định từng luật trên tập eval độc lập
        int evalN = evalSets.size();
        long retainedCount = 0;
        List<Double> evalLifts = new ArrayList<>();

        for (AssociationRuleEntity rule : rules) {
            Set<String> ant = new HashSet<>();
            Set<String> con = new HashSet<>();
            for (AssociationRuleItem item : rule.getItems()) {
                if ("ANTECEDENT".equals(item.getRoleType())) ant.add(item.getDrugCode());
                else con.add(item.getDrugCode());
            }

            long countA = 0;
            long countB = 0;
            long countAB = 0;
            for (Set<String> txItems : evalSets) {
                boolean hasA = txItems.containsAll(ant);
                boolean hasB = txItems.containsAll(con);
                if (hasA) countA++;
                if (hasB) countB++;
                if (hasA && hasB) countAB++;
            }

            double supAB = RuleMetricsCalculator.support(countAB, evalN);
            double supA = RuleMetricsCalculator.support(countA, evalN);
            double supB = RuleMetricsCalculator.support(countB, evalN);
            double conf = RuleMetricsCalculator.confidence(countAB, countA);
            double lift = RuleMetricsCalculator.lift(supAB, supA, supB);

            if ("VALIDATION".equals(scope)) {
                rule.setValidationSupportCount(countAB);
                rule.setValidationSupport(supAB);
                rule.setValidationConfidence(conf);
                rule.setValidationLift(lift);
            } else {
                rule.setTestSupportCount(countAB);
                rule.setTestSupport(supAB);
                rule.setTestConfidence(conf);
                rule.setTestLift(lift);
            }

            if (countAB < 2) {
                rule.setEvidenceStatus("INSUFFICIENT_EVIDENCE");
            } else if (lift >= 1.0 && conf >= run.getMinConfidence()) {
                rule.setEvidenceStatus("VALIDATED_STRONG");
                retainedCount++;
                evalLifts.add(lift);
            } else if (lift >= 1.0) {
                rule.setEvidenceStatus("VALIDATED_MODERATE");
                retainedCount++;
                evalLifts.add(lift);
            } else {
                rule.setEvidenceStatus("WEAK_IN_" + scope);
            }
        }
        associationRuleRepository.saveAll(rules);

        double ruleRetentionRate = rules.isEmpty() ? 0.0 : (double) retainedCount / rules.size();
        double medianLift = computeMedianLift(rules, scope);

        // 2. Xây dựng baseline từ tập TRAIN (Popularity & Simple Pairwise Co-occurrence)
        List<String> popularTrainDrugs = computePopularityRanking(trainTxs);
        Map<String, Map<String, Long>> trainPairwiseCooc = computePairwiseCooccurrence(trainTxs);

        // 3. Thực nghiệm che giấu item (Masked-Item Evaluation) cho K = 3, 5, 10
        evaluationResultRepository.deleteByMiningRunIdAndEvalScope(miningRunId, scope);
        evaluationResultRepository.flush();
        List<EvaluationResult> savedResults = new ArrayList<>();

        for (int k : K_VALUES) {
            EvalSummary summary = runMaskedItemEvaluation(evalSets, rules, popularTrainDrugs, trainPairwiseCooc, k);
            EvaluationResult er = new EvaluationResult();
            er.setMiningRunId(miningRunId);
            er.setEvalScope(scope);
            er.setKValue(k);
            er.setPrecisionAtK(summary.precision);
            er.setRecallAtK(summary.recall);
            er.setHitRateAtK(summary.hitRate);
            er.setF1AtK(summary.f1);
            er.setCoverage(summary.coverage);
            er.setRuleRetentionRate(ruleRetentionRate);
            er.setMedianLift(medianLift);
            er.setBaselinePopPrecision(summary.baselinePopPrecision);
            er.setBaselineCoocPrecision(summary.baselineCoocPrecision);
            er.setEvaluatedTransactions(summary.evaluatedCount);
            er.setEvaluatedAt(LocalDateTime.now());
            savedResults.add(evaluationResultRepository.save(er));
        }

        auditLogService.log(username, "EVALUATE_MODEL", "MiningRun#" + miningRunId,
                "Scope=" + scope + ", Retention=" + String.format("%.2f%%", ruleRetentionRate * 100));
        return savedResults;
    }

    private EvalSummary runMaskedItemEvaluation(
            List<Set<String>> evalSets,
            List<AssociationRuleEntity> rules,
            List<String> popularTrainDrugs,
            Map<String, Map<String, Long>> trainCooc,
            int k) {
        Random rng = new Random(42L);
        int evaluated = 0;
        int covered = 0;
        double sumPrecision = 0.0;
        double sumRecall = 0.0;
        double sumHit = 0.0;
        double sumBasePopPrec = 0.0;
        double sumBaseCoocPrec = 0.0;

        // Chuẩn bị trước cấu trúc rule để tra cứu nhanh
        record ParsedRule(Set<String> ant, Set<String> con, double score) {}
        List<ParsedRule> parsedRules = new ArrayList<>(rules.size());
        for (AssociationRuleEntity r : rules) {
            Set<String> ant = new HashSet<>();
            Set<String> con = new HashSet<>();
            for (AssociationRuleItem it : r.getItems()) {
                if ("ANTECEDENT".equals(it.getRoleType())) ant.add(it.getDrugCode());
                else con.add(it.getDrugCode());
            }
            parsedRules.add(new ParsedRule(ant, con, r.getLift() * r.getConfidence()));
        }
        parsedRules.sort((a, b) -> Double.compare(b.score(), a.score()));

        for (Set<String> tx : evalSets) {
            if (tx.size() < 2) continue;
            List<String> items = new ArrayList<>(tx);
            Collections.sort(items);
            Collections.shuffle(items, rng);

            int hideCount = Math.max(1, (int) Math.round(items.size() * 0.30));
            if (hideCount >= items.size()) hideCount = items.size() - 1;

            Set<String> hidden = new HashSet<>(items.subList(0, hideCount));
            Set<String> observed = new HashSet<>(items.subList(hideCount, items.size()));
            evaluated++;

            // Dự đoán bằng luật kết hợp
            Map<String, Double> ruleScores = new LinkedHashMap<>();
            for (ParsedRule pr : parsedRules) {
                if (observed.containsAll(pr.ant())) {
                    for (String cand : pr.con()) {
                        if (!observed.contains(cand)) {
                            ruleScores.merge(cand, pr.score(), Math::max);
                        }
                    }
                }
            }
            List<String> predicted = ruleScores.entrySet().stream()
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                    .limit(k)
                    .map(Map.Entry::getKey)
                    .toList();

            if (!predicted.isEmpty()) covered++;
            long hits = predicted.stream().filter(hidden::contains).count();
            sumPrecision += (double) hits / k;
            sumRecall += (double) hits / hidden.size();
            if (hits > 0) sumHit += 1.0;

            // Baseline 1: Top-K phổ biến
            List<String> popPred = popularTrainDrugs.stream()
                    .filter(d -> !observed.contains(d))
                    .limit(k)
                    .toList();
            long popHits = popPred.stream().filter(hidden::contains).count();
            sumBasePopPrec += (double) popHits / k;

            // Baseline 2: Tần suất đồng xuất hiện đơn giản trên TRAIN
            Map<String, Long> coocScores = new HashMap<>();
            for (String obs : observed) {
                Map<String, Long> neighbors = trainCooc.getOrDefault(obs, Collections.emptyMap());
                for (Map.Entry<String, Long> e : neighbors.entrySet()) {
                    if (!observed.contains(e.getKey())) {
                        coocScores.merge(e.getKey(), e.getValue(), Long::sum);
                    }
                }
            }
            List<String> coocPred = coocScores.entrySet().stream()
                    .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                    .limit(k)
                    .map(Map.Entry::getKey)
                    .toList();
            long coocHits = coocPred.stream().filter(hidden::contains).count();
            sumBaseCoocPrec += (double) coocHits / k;
        }

        EvalSummary s = new EvalSummary();
        s.evaluatedCount = evaluated;
        if (evaluated > 0) {
            s.precision = sumPrecision / evaluated;
            s.recall = sumRecall / evaluated;
            s.hitRate = sumHit / evaluated;
            s.f1 = (s.precision + s.recall) > 0 ? (2.0 * s.precision * s.recall) / (s.precision + s.recall) : 0.0;
            s.coverage = (double) covered / evaluated;
            s.baselinePopPrecision = sumBasePopPrec / evaluated;
            s.baselineCoocPrecision = sumBaseCoocPrec / evaluated;
        }
        return s;
    }

    private List<String> computePopularityRanking(List<MiningTransaction> trainTxs) {
        Map<String, Long> counts = new HashMap<>();
        for (MiningTransaction tx : trainTxs) {
            for (MiningTransactionItem item : tx.getItems()) {
                counts.merge(item.getDrugCode(), 1L, Long::sum);
            }
        }
        return counts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(Map.Entry::getKey)
                .toList();
    }

    private Map<String, Map<String, Long>> computePairwiseCooccurrence(List<MiningTransaction> trainTxs) {
        Map<String, Map<String, Long>> cooc = new HashMap<>();
        for (MiningTransaction tx : trainTxs) {
            List<String> codes = tx.getItems().stream().map(MiningTransactionItem::getDrugCode).toList();
            for (int i = 0; i < codes.size(); i++) {
                for (int j = i + 1; j < codes.size(); j++) {
                    String a = codes.get(i);
                    String b = codes.get(j);
                    cooc.computeIfAbsent(a, k -> new HashMap<>()).merge(b, 1L, Long::sum);
                    cooc.computeIfAbsent(b, k -> new HashMap<>()).merge(a, 1L, Long::sum);
                }
            }
        }
        return cooc;
    }

    private double computeMedianLift(List<AssociationRuleEntity> rules, String scope) {
        List<Double> lifts = new ArrayList<>();
        for (AssociationRuleEntity r : rules) {
            Double l = "TEST".equals(scope) ? r.getTestLift() : r.getValidationLift();
            if (l != null && l > 0.0) {
                lifts.add(l);
            } else if (r.getLift() != null) {
                lifts.add(r.getLift());
            }
        }
        if (lifts.isEmpty()) return 0.0;
        Collections.sort(lifts);
        int mid = lifts.size() / 2;
        return lifts.size() % 2 == 0 ? (lifts.get(mid - 1) + lifts.get(mid)) / 2.0 : lifts.get(mid);
    }

    private static class EvalSummary {
        int evaluatedCount;
        double precision;
        double recall;
        double hitRate;
        double f1;
        double coverage;
        double baselinePopPrecision;
        double baselineCoocPrecision;
    }
}
