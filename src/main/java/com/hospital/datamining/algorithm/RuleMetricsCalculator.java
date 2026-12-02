package com.hospital.datamining.algorithm;

/**
 * Bộ tính toán chuẩn các chỉ số thống kê của luật kết hợp:
 * Support, Confidence, Lift, Leverage, Conviction.
 */
public final class RuleMetricsCalculator {
    private static final double CONVICTION_CAP = 999.999;

    private RuleMetricsCalculator() {
    }

    public static double support(long countAB, long totalTransactions) {
        if (totalTransactions <= 0) {
            return 0.0;
        }
        return (double) countAB / totalTransactions;
    }

    public static double confidence(long countAB, long countA) {
        if (countA <= 0) {
            return 0.0;
        }
        return (double) countAB / countA;
    }

    public static double lift(double supportAB, double supportA, double supportB) {
        if (supportA <= 0.0 || supportB <= 0.0) {
            return 0.0;
        }
        return supportAB / (supportA * supportB);
    }

    public static double leverage(double supportAB, double supportA, double supportB) {
        return supportAB - (supportA * supportB);
    }

    public static double conviction(double supportB, double confidence) {
        if (confidence >= 1.0 - 1e-12) {
            return CONVICTION_CAP;
        }
        return Math.min(CONVICTION_CAP, (1.0 - supportB) / (1.0 - confidence));
    }
}
