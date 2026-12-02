package com.hospital.datamining.evaluation;

import com.hospital.datamining.algorithm.RuleMetricsCalculator;
import com.hospital.datamining.model.MiningService;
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

    public static final List<Integer> K_VALUES = List.of(3, 5, 10);

    public enum RankingStrategy {
        CONFIDENCE,
        LIFT,
        LIFT_X_CONF,
        CONF_LOG_SUPPORT,
        CONF_LIFT_LOG_SUPPORT,
        NORMALIZED_COMPOSITE
    }

    private final MiningRunRepository miningRunRepository;
    private final MiningService miningService;
    private final AssociationRuleRepository associationRuleRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final AuditLogService auditLogService;

    public ModelEvaluationService(
            MiningRunRepository miningRunRepository,
            MiningService miningService,
            AssociationRuleRepository associationRuleRepository,
            EvaluationResultRepository evaluationResultRepository,
            AuditLogService auditLogService) {
        this.miningRunRepository = miningRunRepository;
        this.miningService = miningService;
        this.associationRuleRepository = associationRuleRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public List<EvaluationResult> evaluateRun(Long miningRunId, String evalScope, String username) {
        return evaluateRunWithStrategy(miningRunId, evalScope, RankingStrategy.LIFT_X_CONF, 0.30, false, false, username);
    }

    @Transactional
    public List<EvaluationResult> evaluateRunWithStrategy(
            Long miningRunId,
            String evalScope,
            RankingStrategy rankingStrategy,
            double hideRatio,
            boolean hideOneMode,
            boolean singleConsequentOnly,
            String username) {
        MiningRun run = miningRunRepository.findById(miningRunId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lần chạy ID=" + miningRunId));
        if (!"COMPLETED".equals(run.getStatus())) {
            throw new BusinessValidationException("Chỉ đánh giá được lần chạy đã hoàn thành (COMPLETED).");
        }

        String scope = "TEST".equalsIgnoreCase(evalScope) ? "TEST" : "VALIDATION";
        List<MiningTransaction> evalTxs = miningService.loadTransactionsForScope(
                run.getDatasetId(), run.getPreprocessingRunId(), run.getTransactionMethod(), scope);
        List<MiningTransaction> trainTxs = miningService.loadTransactionsForScope(
                run.getDatasetId(), run.getPreprocessingRunId(), run.getTransactionMethod(), "TRAIN");

        if (evalTxs.isEmpty()) {
            throw new BusinessValidationException("Không có dữ liệu giao dịch cho tập " + scope);
        }

        // Kiểm tra chống rò rỉ bệnh nhân giữa TRAIN và evalScope
        Set<Long> trainPatients = new HashSet<>();
        for (MiningTransaction tx : trainTxs) trainPatients.add(tx.getSubjectId());
        for (MiningTransaction tx : evalTxs) {
            if (trainPatients.contains(tx.getSubjectId())) {
                throw new BusinessValidationException("Phát hiện rò rỉ bệnh nhân #" + tx.getSubjectId() + " giữa TRAIN và " + scope);
            }
        }

        List<AssociationRuleEntity> rules = associationRuleRepository.findByMiningRunIdWithItems(miningRunId);
        List<Set<String>> evalSets = evalTxs.stream()
                .map(tx -> {
                    Set<String> set = new TreeSet<>();
                    for (MiningTransactionItem item : tx.getItems()) set.add(item.getDrugCode());
                    return set;
                })
                .toList();

        // 1. Đánh giá độ ổn định từng luật trên tập eval độc lập (KHÔNG ghi đè VALIDATION khi chạy TEST)
        RetentionSummary retention = evaluateRuleRetention(rules, evalSets, scope, run.getMinConfidence(), run.getMinSupportCount());
        associationRuleRepository.saveAll(rules);

        // 2. Xây dựng 5 baselines từ tập TRAIN
        BaselineModels baselines = buildBaselineModels(trainTxs);

        // 3. Đánh giá che giấu item cho K = 3, 5, 10
        evaluationResultRepository.deleteByMiningRunIdAndEvalScope(miningRunId, scope);
        evaluationResultRepository.flush();
        List<EvaluationResult> savedResults = new ArrayList<>();

        for (int k : K_VALUES) {
            EvalSummary summary = runMaskedItemEvaluation(
                    evalSets, rules, baselines, k, rankingStrategy, hideRatio, hideOneMode, singleConsequentOnly);
            EvaluationResult er = new EvaluationResult();
            er.setMiningRunId(miningRunId);
            er.setEvalScope(scope);
            er.setKValue(k);
            er.setPrecisionAtK(summary.precision);
            er.setRecallAtK(summary.recall);
            er.setHitRateAtK(summary.hitRate);
            er.setF1AtK(summary.f1);
            er.setMacroF1AtK(summary.macroF1);
            er.setMicroF1AtK(summary.microF1);
            er.setMrr(summary.mrr);
            er.setNdcgAtK(summary.ndcg);
            er.setCoverage(summary.queryCoverage);
            er.setQueryCoverage(summary.queryCoverage);
            er.setItemCoverage(summary.itemCoverage);
            er.setRuleRetentionRate(retention.relaxedRetentionRate);
            er.setStrictRetentionRate(retention.strictRetentionRate);
            er.setRelaxedRetentionRate(retention.relaxedRetentionRate);
            er.setPositiveRetentionRate(retention.positiveRetentionRate);
            er.setInsufficientEvidenceRate(retention.insufficientEvidenceRate);
            er.setMedianLift(retention.medianLift);
            er.setBaselinePopPrecision(summary.baselinePopPrecision);
            er.setBaselineCoocPrecision(summary.baselineCoocPrecision);
            er.setBaselineJaccardPrecision(summary.baselineJaccardPrecision);
            er.setBaselineCondProbPrecision(summary.baselineCondProbPrecision);
            er.setBaselineCosinePrecision(summary.baselineCosinePrecision);
            er.setHideRatio(hideOneMode ? 0.0 : hideRatio);
            er.setRankingStrategy(rankingStrategy.name());
            er.setEvaluatedTransactions(summary.evaluatedCount);
            er.setEvaluatedAt(LocalDateTime.now());
            savedResults.add(evaluationResultRepository.save(er));
        }

        auditLogService.log(username, "EVALUATE_MODEL", "MiningRun#" + miningRunId,
                "Scope=" + scope + ", RelaxedRetention=" + String.format("%.2f%%", retention.relaxedRetentionRate * 100)
                        + ", StrictRetention=" + String.format("%.2f%%", retention.strictRetentionRate * 100));
        return savedResults;
    }

    public RetentionSummary evaluateRuleRetention(
            List<AssociationRuleEntity> rules,
            List<Set<String>> evalSets,
            String scope,
            double minConfidence,
            int minSupportCount) {
        RetentionSummary rs = new RetentionSummary();
        if (rules.isEmpty() || evalSets.isEmpty()) {
            return rs;
        }
        int evalN = evalSets.size();
        long strictCount = 0;
        long relaxedCount = 0;
        long positiveCount = 0;
        long insufficientCount = 0;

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

            Double finiteSup = RuleMetricsCalculator.toNullableFinite(supAB);
            Double finiteConf = RuleMetricsCalculator.toNullableFinite(conf);
            Double finiteLift = RuleMetricsCalculator.toNullableFinite(lift);

            if ("VALIDATION".equals(scope)) {
                rule.setValidationSupportCount(countAB);
                rule.setValidationSupport(finiteSup);
                rule.setValidationConfidence(finiteConf);
                rule.setValidationLift(finiteLift);
            } else {
                rule.setTestSupportCount(countAB);
                rule.setTestSupport(finiteSup);
                rule.setTestConfidence(finiteConf);
                rule.setTestLift(finiteLift);
            }

            boolean validLift = finiteLift != null && finiteLift >= 1.0;
            String status;
            if (countAB >= Math.max(2, minSupportCount) && validLift && finiteConf != null && finiteConf >= minConfidence) {
                status = "VALIDATED_STRONG";
                strictCount++;
                relaxedCount++;
                positiveCount++;
            } else if (countAB >= 2 && validLift) {
                status = "VALIDATED_MODERATE";
                relaxedCount++;
                positiveCount++;
            } else if (countAB >= 1 && validLift) {
                status = "INSUFFICIENT_EVIDENCE";
                insufficientCount++;
                positiveCount++;
            } else if (countAB < 2) {
                status = "INSUFFICIENT_EVIDENCE";
                insufficientCount++;
            } else {
                status = "WEAK_IN_" + scope;
            }

            if ("VALIDATION".equals(scope)) {
                rule.setValidationEvidenceStatus(status);
            } else {
                rule.setTestEvidenceStatus(status);
            }
            rule.setEvidenceStatus(status);
        }

        double n = rules.size();
        rs.strictRetentionRate = strictCount / n;
        rs.relaxedRetentionRate = relaxedCount / n;
        rs.positiveRetentionRate = positiveCount / n;
        rs.insufficientEvidenceRate = insufficientCount / n;
        rs.medianLift = computeMedianLift(rules, scope);
        return rs;
    }

    /**
     * Tính trung vị Lift trên tập evalScope.
     * SỬA LỖI RÒ RỈ: Tuyệt đối KHÔNG fallback sang Train Lift khi validationLift/testLift null hoặc <= 0.
     */
    public double computeMedianLift(List<AssociationRuleEntity> rules, String scope) {
        List<Double> lifts = new ArrayList<>();
        for (AssociationRuleEntity r : rules) {
            Double l = "TEST".equals(scope) ? r.getTestLift() : r.getValidationLift();
            if (l != null && !Double.isNaN(l) && !Double.isInfinite(l) && l > 0.0) {
                lifts.add(l);
            }
        }
        if (lifts.isEmpty()) {
            return 0.0;
        }
        Collections.sort(lifts);
        int m = lifts.size();
        return (m % 2 == 1) ? lifts.get(m / 2) : (lifts.get(m / 2 - 1) + lifts.get(m / 2)) / 2.0;
    }

    public BaselineModels buildBaselineModels(List<MiningTransaction> trainTxs) {
        Map<String, Long> itemCounts = new HashMap<>();
        Map<String, Map<String, Long>> pairwiseCooc = new HashMap<>();
        for (MiningTransaction tx : trainTxs) {
            List<String> items = tx.getItems().stream()
                    .map(MiningTransactionItem::getDrugCode)
                    .distinct()
                    .toList();
            for (String code : items) {
                itemCounts.merge(code, 1L, Long::sum);
            }
            for (int i = 0; i < items.size(); i++) {
                for (int j = 0; j < items.size(); j++) {
                    if (i != j) {
                        pairwiseCooc.computeIfAbsent(items.get(i), k -> new HashMap<>())
                                .merge(items.get(j), 1L, Long::sum);
                    }
                }
            }
        }
        List<String> popularRank = itemCounts.entrySet().stream()
                .sorted((a, b) -> {
                    int cmp = Long.compare(b.getValue(), a.getValue());
                    return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
                })
                .map(Map.Entry::getKey)
                .toList();
        return new BaselineModels(itemCounts, pairwiseCooc, popularRank);
    }

    public EvalSummary runMaskedItemEvaluation(
            List<Set<String>> evalSets,
            List<AssociationRuleEntity> rules,
            BaselineModels baselines,
            int k,
            RankingStrategy rankingStrategy,
            double hideRatio,
            boolean hideOneMode,
            boolean singleConsequentOnly) {

        Random rng = new Random(42L);
        int evaluated = 0;
        int covered = 0;
        long totalHits = 0;
        long totalHidden = 0;

        double sumPrecision = 0.0;
        double sumRecall = 0.0;
        double sumHit = 0.0;
        double sumMacroF1 = 0.0;
        double sumMrr = 0.0;
        double sumNdcg = 0.0;

        BaselineAccumulator popAcc = new BaselineAccumulator();
        BaselineAccumulator coocAcc = new BaselineAccumulator();
        BaselineAccumulator jaccardAcc = new BaselineAccumulator();
        BaselineAccumulator condProbAcc = new BaselineAccumulator();
        BaselineAccumulator cosineAcc = new BaselineAccumulator();
        Set<String> predictedCatalog = new HashSet<>();

        List<ParsedRule> parsedRules = parseAndScoreRules(rules, rankingStrategy, singleConsequentOnly);

        for (Set<String> tx : evalSets) {
            if (tx.size() < 2) continue;
            List<String> items = new ArrayList<>(tx);
            Collections.sort(items);
            Collections.shuffle(items, rng);

            int hideCount = hideOneMode ? 1 : Math.max(1, (int) Math.round(items.size() * hideRatio));
            if (hideCount >= items.size()) hideCount = items.size() - 1;

            Set<String> hidden = new HashSet<>(items.subList(0, hideCount));
            Set<String> observed = new HashSet<>(items.subList(hideCount, items.size()));
            evaluated++;
            totalHidden += hidden.size();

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
                    .sorted((a, b) -> {
                        int cmp = Double.compare(b.getValue(), a.getValue());
                        return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
                    })
                    .limit(k)
                    .map(Map.Entry::getKey)
                    .toList();

            if (!predicted.isEmpty()) {
                covered++;
                predictedCatalog.addAll(predicted);
            }
            long hits = predicted.stream().filter(hidden::contains).count();
            totalHits += hits;
            double p = (double) hits / k;
            double r = (double) hits / hidden.size();
            sumPrecision += p;
            sumRecall += r;
            if (hits > 0) sumHit += 1.0;
            if (p + r > 0) sumMacroF1 += (2.0 * p * r) / (p + r);
            sumMrr += computeMrr(predicted, hidden);
            sumNdcg += computeNdcg(predicted, hidden, k);

            // Baseline 1: Popularity
            List<String> popPred = baselines.popularRank().stream()
                    .filter(d -> !observed.contains(d))
                    .limit(k)
                    .toList();
            popAcc.record(popPred, hidden, k);

            // Baselines 2-5: Pairwise Co-occurrence, Jaccard, ConditionalProb, Cosine
            Map<String, Double> coocScores = new HashMap<>();
            Map<String, Double> jaccardScores = new HashMap<>();
            Map<String, Double> condProbScores = new HashMap<>();
            Map<String, Double> cosineScores = new HashMap<>();

            for (String obs : observed) {
                long countObs = baselines.itemCounts().getOrDefault(obs, 0L);
                Map<String, Long> neighbors = baselines.pairwiseCooc().getOrDefault(obs, Collections.emptyMap());
                for (Map.Entry<String, Long> e : neighbors.entrySet()) {
                    String cand = e.getKey();
                    if (observed.contains(cand)) continue;
                    long co = e.getValue();
                    long countCand = baselines.itemCounts().getOrDefault(cand, 0L);
                    coocScores.merge(cand, (double) co, Double::sum);
                    long union = countObs + countCand - co;
                    if (union > 0) {
                        jaccardScores.merge(cand, (double) co / union, Double::sum);
                    }
                    if (countObs > 0) {
                        condProbScores.merge(cand, (double) co / countObs, Double::sum);
                    }
                    if (countObs > 0 && countCand > 0) {
                        cosineScores.merge(cand, co / Math.sqrt((double) countObs * countCand), Double::sum);
                    }
                }
            }
            coocAcc.record(topKFromScoreMap(coocScores, k), hidden, k);
            jaccardAcc.record(topKFromScoreMap(jaccardScores, k), hidden, k);
            condProbAcc.record(topKFromScoreMap(condProbScores, k), hidden, k);
            cosineAcc.record(topKFromScoreMap(cosineScores, k), hidden, k);
        }

        EvalSummary s = new EvalSummary();
        s.evaluatedCount = evaluated;
        if (evaluated > 0) {
            s.precision = sumPrecision / evaluated;
            s.recall = sumRecall / evaluated;
            s.hitRate = sumHit / evaluated;
            s.f1 = (s.precision + s.recall) > 0 ? (2.0 * s.precision * s.recall) / (s.precision + s.recall) : 0.0;
            s.macroF1 = sumMacroF1 / evaluated;
            long denomMicro = (long) evaluated * k + totalHidden;
            s.microF1 = denomMicro > 0 ? (2.0 * totalHits) / denomMicro : 0.0;
            s.mrr = sumMrr / evaluated;
            s.ndcg = sumNdcg / evaluated;
            s.queryCoverage = (double) covered / evaluated;
            int catalogSize = Math.max(1, baselines.itemCounts().size());
            s.itemCoverage = (double) predictedCatalog.size() / catalogSize;

            s.baselinePopPrecision = popAcc.meanPrecision(evaluated);
            s.baselineCoocPrecision = coocAcc.meanPrecision(evaluated);
            s.baselineJaccardPrecision = jaccardAcc.meanPrecision(evaluated);
            s.baselineCondProbPrecision = condProbAcc.meanPrecision(evaluated);
            s.baselineCosinePrecision = cosineAcc.meanPrecision(evaluated);

            s.baselinePopMetrics = popAcc.summarize(evaluated);
            s.baselineCoocMetrics = coocAcc.summarize(evaluated);
            s.baselineJaccardMetrics = jaccardAcc.summarize(evaluated);
            s.baselineCondProbMetrics = condProbAcc.summarize(evaluated);
            s.baselineCosineMetrics = cosineAcc.summarize(evaluated);
        }
        return s;
    }

    private record ParsedRule(Set<String> ant, Set<String> con, double score) {}

    private List<ParsedRule> parseAndScoreRules(
            List<AssociationRuleEntity> rules,
            RankingStrategy strategy,
            boolean singleConsequentOnly) {
        double maxConf = 1.0, maxLift = 1.0, maxSup = 1.0;
        if (strategy == RankingStrategy.NORMALIZED_COMPOSITE && !rules.isEmpty()) {
            maxConf = rules.stream().mapToDouble(AssociationRuleEntity::getConfidence).max().orElse(1.0);
            maxLift = rules.stream().mapToDouble(AssociationRuleEntity::getLift).max().orElse(1.0);
            maxSup = rules.stream().mapToDouble(AssociationRuleEntity::getSupport).max().orElse(1.0);
        }
        List<ParsedRule> parsedRules = new ArrayList<>();
        for (AssociationRuleEntity r : rules) {
            if (singleConsequentOnly && (r.getConsequentSize() == null || r.getConsequentSize() != 1)) {
                continue;
            }
            Set<String> ant = new HashSet<>();
            Set<String> con = new HashSet<>();
            for (AssociationRuleItem it : r.getItems()) {
                if ("ANTECEDENT".equals(it.getRoleType())) ant.add(it.getDrugCode());
                else con.add(it.getDrugCode());
            }
            double score = switch (strategy) {
                case CONFIDENCE -> r.getConfidence();
                case LIFT -> r.getLift();
                case CONF_LOG_SUPPORT -> r.getConfidence() * Math.log1p(r.getSupportCount());
                case CONF_LIFT_LOG_SUPPORT -> r.getConfidence() * r.getLift() * Math.log1p(r.getSupportCount());
                case NORMALIZED_COMPOSITE -> ((r.getConfidence() / Math.max(1e-9, maxConf))
                        + (r.getLift() / Math.max(1e-9, maxLift))
                        + (r.getSupport() / Math.max(1e-9, maxSup))) / 3.0;
                case LIFT_X_CONF -> r.getLift() * r.getConfidence();
            };
            parsedRules.add(new ParsedRule(ant, con, score));
        }
        parsedRules.sort((a, b) -> Double.compare(b.score(), a.score()));
        return parsedRules;
    }

    private List<String> topKFromScoreMap(Map<String, Double> scores, int k) {
        return scores.entrySet().stream()
                .sorted((a, b) -> {
                    int cmp = Double.compare(b.getValue(), a.getValue());
                    return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
                })
                .limit(k)
                .map(Map.Entry::getKey)
                .toList();
    }

    private double computeMrr(List<String> predicted, Set<String> hidden) {
        for (int i = 0; i < predicted.size(); i++) {
            if (hidden.contains(predicted.get(i))) {
                return 1.0 / (i + 1);
            }
        }
        return 0.0;
    }

    private double computeNdcg(List<String> predicted, Set<String> hidden, int k) {
        double dcg = 0.0;
        for (int i = 0; i < predicted.size(); i++) {
            if (hidden.contains(predicted.get(i))) {
                dcg += 1.0 / (Math.log(i + 2.0) / Math.log(2.0));
            }
        }
        int idealHits = Math.min(k, hidden.size());
        if (idealHits == 0) return 0.0;
        double idcg = 0.0;
        for (int i = 0; i < idealHits; i++) {
            idcg += 1.0 / (Math.log(i + 2.0) / Math.log(2.0));
        }
        return idcg > 0 ? dcg / idcg : 0.0;
    }

    public record BaselineModels(
            Map<String, Long> itemCounts,
            Map<String, Map<String, Long>> pairwiseCooc,
            List<String> popularRank) {}

    public record BaselineMetrics(double precision, double recall, double hitRate, double f1, double mrr, double ndcg) {}

    private static class BaselineAccumulator {
        double sumP, sumR, sumHit, sumMrr, sumNdcg;

        void record(List<String> pred, Set<String> hidden, int k) {
            long hits = pred.stream().filter(hidden::contains).count();
            sumP += (double) hits / k;
            sumR += (double) hits / hidden.size();
            if (hits > 0) sumHit += 1.0;
            for (int i = 0; i < pred.size(); i++) {
                if (hidden.contains(pred.get(i))) {
                    sumMrr += 1.0 / (i + 1);
                    break;
                }
            }
            double dcg = 0.0;
            for (int i = 0; i < pred.size(); i++) {
                if (hidden.contains(pred.get(i))) dcg += 1.0 / (Math.log(i + 2.0) / Math.log(2.0));
            }
            int ideal = Math.min(k, hidden.size());
            double idcg = 0.0;
            for (int i = 0; i < ideal; i++) idcg += 1.0 / (Math.log(i + 2.0) / Math.log(2.0));
            sumNdcg += (idcg > 0 ? dcg / idcg : 0.0);
        }

        double meanPrecision(int n) {
            return n > 0 ? sumP / n : 0.0;
        }

        BaselineMetrics summarize(int n) {
            if (n <= 0) return new BaselineMetrics(0, 0, 0, 0, 0, 0);
            double p = sumP / n, r = sumR / n;
            double f1 = (p + r) > 0 ? (2.0 * p * r) / (p + r) : 0.0;
            return new BaselineMetrics(p, r, sumHit / n, f1, sumMrr / n, sumNdcg / n);
        }
    }

    public static class RetentionSummary {
        public double strictRetentionRate;
        public double relaxedRetentionRate;
        public double positiveRetentionRate;
        public double insufficientEvidenceRate;
        public double medianLift;
    }

    public static class EvalSummary {
        public int evaluatedCount;
        public double precision;
        public double recall;
        public double hitRate;
        public double f1;
        public double macroF1;
        public double microF1;
        public double mrr;
        public double ndcg;
        public double queryCoverage;
        public double itemCoverage;
        public double baselinePopPrecision;
        public double baselineCoocPrecision;
        public double baselineJaccardPrecision;
        public double baselineCondProbPrecision;
        public double baselineCosinePrecision;
        public BaselineMetrics baselinePopMetrics;
        public BaselineMetrics baselineCoocMetrics;
        public BaselineMetrics baselineJaccardMetrics;
        public BaselineMetrics baselineCondProbMetrics;
        public BaselineMetrics baselineCosineMetrics;
    }
}
