package com.hospital.datamining.evaluation;

import com.hospital.entity.EvaluationResult;
import com.hospital.entity.MiningRun;
import com.hospital.repository.EvaluationResultRepository;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Bộ chọn mô hình khách quan dựa hoàn toàn trên chỉ số đánh giá tập Validation
 * (KHÔNG dùng tập Test để chọn tham số; KHÔNG để Apriori thắng FP-Growth chỉ do thứ tự vòng lặp khi hòa metric).
 */
@Service
public class ModelSelectionService {

    public record CandidateScore(
            MiningRun run,
            EvaluationResult valAt5,
            double compositeScore,
            String rationale) {}

    private static final double EPS = 1e-6;
    private final EvaluationResultRepository evaluationResultRepository;

    public ModelSelectionService(EvaluationResultRepository evaluationResultRepository) {
        this.evaluationResultRepository = evaluationResultRepository;
    }

    public CandidateScore selectBestModelOnValidation(List<MiningRun> candidateRuns, long minRequiredRules) {
        if (candidateRuns == null || candidateRuns.isEmpty()) {
            return null;
        }

        List<CandidateScore> eligible = new ArrayList<>();
        for (MiningRun run : candidateRuns) {
            if (!"COMPLETED".equals(run.getStatus())) continue;
            if (!"TRAIN".equalsIgnoreCase(run.getSplitScope())) continue;
            if (run.getRuleCount() < minRequiredRules) continue;

            List<EvaluationResult> evals = evaluationResultRepository.findByMiningRunIdOrderByEvalScopeAscKValueAsc(run.getId());
            EvaluationResult valAt5 = evals.stream()
                    .filter(e -> "VALIDATION".equals(e.getEvalScope()) && e.getKValue() == 5)
                    .findFirst().orElse(null);
            if (valAt5 == null) continue;

            double composite = computeValidationCompositeScore(valAt5);
            String note = String.format(
                    "%s (Method=%s, minSup=%.2f, minConf=%.2f, minLift=%.2f): Val F1@5=%.4f, NDCG@5=%.4f, MRR=%.4f, RelaxedRetention=%.2f%%, QueryCov=%.2f%%, Time=%dms",
                    run.getAlgorithmName(), run.getTransactionMethod(),
                    run.getMinSupport(), run.getMinConfidence(), run.getMinLift(),
                    valAt5.getF1AtK(), valAt5.getNdcgAtK(), valAt5.getMrr(),
                    valAt5.getRelaxedRetentionRate() * 100.0, valAt5.getQueryCoverage() * 100.0,
                    run.getExecutionTimeMs());
            eligible.add(new CandidateScore(run, valAt5, composite, note));
        }

        if (eligible.isEmpty()) {
            // Nới lỏng minRequiredRules nếu tập thưa chỉ sinh < minRequiredRules luật
            for (MiningRun run : candidateRuns) {
                if (!"COMPLETED".equals(run.getStatus()) || !"TRAIN".equalsIgnoreCase(run.getSplitScope()) || run.getRuleCount() <= 0) {
                    continue;
                }
                List<EvaluationResult> evals = evaluationResultRepository.findByMiningRunIdOrderByEvalScopeAscKValueAsc(run.getId());
                EvaluationResult valAt5 = evals.stream()
                        .filter(e -> "VALIDATION".equals(e.getEvalScope()) && e.getKValue() == 5)
                        .findFirst().orElse(null);
                if (valAt5 != null) {
                    eligible.add(new CandidateScore(run, valAt5, computeValidationCompositeScore(valAt5),
                            "Fallback candidate " + run.getRunCode()));
                }
            }
        }

        if (eligible.isEmpty()) {
            return null;
        }

        eligible.sort((a, b) -> {
            // 1. Tổng điểm Validation composite
            int cmp = compareDesc(a.compositeScore(), b.compositeScore());
            if (cmp != 0) return cmp;
            // 2. Validation F1@5
            cmp = compareDesc(a.valAt5().getF1AtK(), b.valAt5().getF1AtK());
            if (cmp != 0) return cmp;
            // 3. Validation NDCG@5
            cmp = compareDesc(a.valAt5().getNdcgAtK(), b.valAt5().getNdcgAtK());
            if (cmp != 0) return cmp;
            // 4. Validation Strict Retention Rate
            cmp = compareDesc(a.valAt5().getStrictRetentionRate(), b.valAt5().getStrictRetentionRate());
            if (cmp != 0) return cmp;
            // 5. Hiệu năng thực thi nhanh hơn (thưởng thuật toán nhanh hơn như FP-Growth khi đồng chất lượng luật)
            cmp = Long.compare(a.run().getExecutionTimeMs(), b.run().getExecutionTimeMs());
            if (cmp != 0) return cmp;
            // 6. Ít bộ nhớ hơn
            cmp = Long.compare(a.run().getMemoryUsedBytes(), b.run().getMemoryUsedBytes());
            if (cmp != 0) return cmp;
            return a.run().getRunCode().compareTo(b.run().getRunCode());
        });

        return eligible.get(0);
    }

    public double computeValidationCompositeScore(EvaluationResult valAt5) {
        if (valAt5 == null) return 0.0;
        // Cân bằng độ chính xác khôi phục (F1@5, NDCG@5) + độ bao phủ truy vấn + độ bền vững luật
        return 0.45 * valAt5.getF1AtK()
                + 0.25 * valAt5.getNdcgAtK()
                + 0.15 * valAt5.getRelaxedRetentionRate()
                + 0.15 * valAt5.getQueryCoverage();
    }

    private int compareDesc(double a, double b) {
        if (Math.abs(a - b) <= EPS) return 0;
        return Double.compare(b, a);
    }
}
