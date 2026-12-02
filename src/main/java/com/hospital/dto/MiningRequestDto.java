package com.hospital.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class MiningRequestDto {
    @NotNull
    private Long datasetId;

    private Long preprocessingRunId;
    private String transactionMethod = "ADMISSION";
    private String splitScope = "TRAIN";

    @DecimalMin("0.001")
    @DecimalMax("1.0")
    private double minSupport = 0.05;

    @DecimalMin("0.05")
    @DecimalMax("1.0")
    private double minConfidence = 0.50;

    @DecimalMin("0.1")
    private double minLift = 1.0;

    @Min(1)
    private int minSupportCount = 3;

    @Min(2)
    @Max(5)
    private int maxItemsetSize = 3;

    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public String getTransactionMethod() { return transactionMethod; }
    public void setTransactionMethod(String transactionMethod) { this.transactionMethod = transactionMethod; }
    public String getSplitScope() { return splitScope; }
    public void setSplitScope(String splitScope) { this.splitScope = splitScope; }
    public double getMinSupport() { return minSupport; }
    public void setMinSupport(double minSupport) { this.minSupport = minSupport; }
    public double getMinConfidence() { return minConfidence; }
    public void setMinConfidence(double minConfidence) { this.minConfidence = minConfidence; }
    public double getMinLift() { return minLift; }
    public void setMinLift(double minLift) { this.minLift = minLift; }
    public int getMinSupportCount() { return minSupportCount; }
    public void setMinSupportCount(int minSupportCount) { this.minSupportCount = minSupportCount; }
    public int getMaxItemsetSize() { return maxItemsetSize; }
    public void setMaxItemsetSize(int maxItemsetSize) { this.maxItemsetSize = maxItemsetSize; }
}
