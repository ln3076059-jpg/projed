package com.hospital.datamining.algorithm;

/**
 * Cấu hình tham số cho một lần chạy khai phá luật kết hợp.
 */
public class MiningConfig {
    private double minSupport = 0.02;
    private double minConfidence = 0.50;
    private double minLift = 1.0;
    private int minSupportCount = 2;
    private int maxItemsetSize = 3;
    private String transactionMethod = "ADMISSION";

    public MiningConfig() {
    }

    public MiningConfig(double minSupport, double minConfidence, double minLift, int minSupportCount, int maxItemsetSize) {
        this.minSupport = minSupport;
        this.minConfidence = minConfidence;
        this.minLift = minLift;
        this.minSupportCount = minSupportCount;
        this.maxItemsetSize = maxItemsetSize;
    }

    public long resolveMinRequiredCount(long totalTransactions) {
        if (totalTransactions <= 0) {
            return Long.MAX_VALUE;
        }
        long fromSupport = (long) Math.ceil(minSupport * totalTransactions - 1e-12);
        return Math.max(1L, Math.max(minSupportCount, fromSupport));
    }

    public double getMinSupport() {
        return minSupport;
    }

    public void setMinSupport(double minSupport) {
        this.minSupport = minSupport;
    }

    public double getMinConfidence() {
        return minConfidence;
    }

    public void setMinConfidence(double minConfidence) {
        this.minConfidence = minConfidence;
    }

    public double getMinLift() {
        return minLift;
    }

    public void setMinLift(double minLift) {
        this.minLift = minLift;
    }

    public int getMinSupportCount() {
        return minSupportCount;
    }

    public void setMinSupportCount(int minSupportCount) {
        this.minSupportCount = minSupportCount;
    }

    public int getMaxItemsetSize() {
        return maxItemsetSize;
    }

    public void setMaxItemsetSize(int maxItemsetSize) {
        this.maxItemsetSize = maxItemsetSize;
    }

    public String getTransactionMethod() {
        return transactionMethod;
    }

    public void setTransactionMethod(String transactionMethod) {
        this.transactionMethod = transactionMethod;
    }
}
