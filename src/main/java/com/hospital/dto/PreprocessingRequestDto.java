package com.hospital.dto;

public class PreprocessingRequestDto {
    private Long datasetId;
    private String transactionMethod = "ADMISSION";
    private boolean excludeBaseFluids = true;
    private long seed = 42L;

    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public String getTransactionMethod() { return transactionMethod; }
    public void setTransactionMethod(String transactionMethod) { this.transactionMethod = transactionMethod; }
    public boolean isExcludeBaseFluids() { return excludeBaseFluids; }
    public void setExcludeBaseFluids(boolean excludeBaseFluids) { this.excludeBaseFluids = excludeBaseFluids; }
    public long getSeed() { return seed; }
    public void setSeed(long seed) { this.seed = seed; }
}
