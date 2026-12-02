package com.hospital.datamining.algorithm;

/**
 * Bộ tính toán các chỉ số luật kết hợp chuẩn toán học:
 * Support, Confidence, Lift, Leverage, Conviction.
 * Phân biệt rõ trường hợp mẫu số bằng 0 (Double.NaN) thay vì trả 0.0 âm thầm.
 */
public final class RuleMetricsCalculator {

    public static final double MAX_FINITE_CONVICTION = 999.999;

    private RuleMetricsCalculator() {
    }

    public static double support(long count, long totalTransactions) {
        if (totalTransactions <= 0) {
            return Double.NaN;
        }
        return (double) count / totalTransactions;
    }

    public static double confidence(long countAB, long countA) {
        if (countA <= 0) {
            return Double.NaN;
        }
        return (double) countAB / countA;
    }

    public static double lift(double supportAB, double supportA, double supportB) {
        if (Double.isNaN(supportAB) || Double.isNaN(supportA) || Double.isNaN(supportB)
                || supportA <= 0.0 || supportB <= 0.0) {
            return Double.NaN;
        }
        return supportAB / (supportA * supportB);
    }

    public static double leverage(double supportAB, double supportA, double supportB) {
        if (Double.isNaN(supportAB) || Double.isNaN(supportA) || Double.isNaN(supportB)) {
            return Double.NaN;
        }
        return supportAB - (supportA * supportB);
    }

    public static double conviction(double supportB, double confidence) {
        if (Double.isNaN(supportB) || Double.isNaN(confidence)) {
            return Double.NaN;
        }
        if (confidence >= 1.0 - 1e-12) {
            return Double.POSITIVE_INFINITY;
        }
        double denom = 1.0 - confidence;
        if (denom <= 1e-12) {
            return Double.POSITIVE_INFINITY;
        }
        return (1.0 - supportB) / denom;
    }

    public static Double toNullableFinite(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return null;
        }
        return value;
    }

    public static double toDbFiniteConviction(double convictionValue) {
        if (Double.isNaN(convictionValue)) {
            return 0.0;
        }
        if (Double.isInfinite(convictionValue)) {
            return MAX_FINITE_CONVICTION;
        }
        return Math.min(convictionValue, MAX_FINITE_CONVICTION);
    }
}
