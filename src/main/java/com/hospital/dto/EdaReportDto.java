package com.hospital.dto;

import java.util.List;
import java.util.Map;

public class EdaReportDto {
    private Long datasetId;
    private String datasetName;
    private long totalRawRows;
    private long validCleanedRows;
    private long removedRows;
    private long duplicateRows;
    private long missingDrugRows;
    private long missingHadmRows;
    private long invalidDateRows;
    private long uniquePatients;
    private long uniqueAdmissions;
    private long uniqueRawDrugs;
    private long uniqueStdDrugs;
    private Map<String, Double> missingRatesPercent;
    private List<NameCountDto> topDrugs;
    private List<NameCountDto> transactionLengthDist;
    private List<NameCountDto> topDiagnoses;
    private List<String> heatmapLabels;
    private List<List<Long>> heatmapMatrix;
    private String notes;

    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public String getDatasetName() { return datasetName; }
    public void setDatasetName(String datasetName) { this.datasetName = datasetName; }
    public long getTotalRawRows() { return totalRawRows; }
    public void setTotalRawRows(long totalRawRows) { this.totalRawRows = totalRawRows; }
    public long getValidCleanedRows() { return validCleanedRows; }
    public void setValidCleanedRows(long validCleanedRows) { this.validCleanedRows = validCleanedRows; }
    public long getRemovedRows() { return removedRows; }
    public void setRemovedRows(long removedRows) { this.removedRows = removedRows; }
    public long getDuplicateRows() { return duplicateRows; }
    public void setDuplicateRows(long duplicateRows) { this.duplicateRows = duplicateRows; }
    public long getMissingDrugRows() { return missingDrugRows; }
    public void setMissingDrugRows(long missingDrugRows) { this.missingDrugRows = missingDrugRows; }
    public long getMissingHadmRows() { return missingHadmRows; }
    public void setMissingHadmRows(long missingHadmRows) { this.missingHadmRows = missingHadmRows; }
    public long getInvalidDateRows() { return invalidDateRows; }
    public void setInvalidDateRows(long invalidDateRows) { this.invalidDateRows = invalidDateRows; }
    public long getUniquePatients() { return uniquePatients; }
    public void setUniquePatients(long uniquePatients) { this.uniquePatients = uniquePatients; }
    public long getUniqueAdmissions() { return uniqueAdmissions; }
    public void setUniqueAdmissions(long uniqueAdmissions) { this.uniqueAdmissions = uniqueAdmissions; }
    public long getUniqueRawDrugs() { return uniqueRawDrugs; }
    public void setUniqueRawDrugs(long uniqueRawDrugs) { this.uniqueRawDrugs = uniqueRawDrugs; }
    public long getUniqueStdDrugs() { return uniqueStdDrugs; }
    public void setUniqueStdDrugs(long uniqueStdDrugs) { this.uniqueStdDrugs = uniqueStdDrugs; }
    public Map<String, Double> getMissingRatesPercent() { return missingRatesPercent; }
    public void setMissingRatesPercent(Map<String, Double> missingRatesPercent) { this.missingRatesPercent = missingRatesPercent; }
    public List<NameCountDto> getTopDrugs() { return topDrugs; }
    public void setTopDrugs(List<NameCountDto> topDrugs) { this.topDrugs = topDrugs; }
    public List<NameCountDto> getTransactionLengthDist() { return transactionLengthDist; }
    public void setTransactionLengthDist(List<NameCountDto> transactionLengthDist) { this.transactionLengthDist = transactionLengthDist; }
    public List<NameCountDto> getTopDiagnoses() { return topDiagnoses; }
    public void setTopDiagnoses(List<NameCountDto> topDiagnoses) { this.topDiagnoses = topDiagnoses; }
    public List<String> getHeatmapLabels() { return heatmapLabels; }
    public void setHeatmapLabels(List<String> heatmapLabels) { this.heatmapLabels = heatmapLabels; }
    public List<List<Long>> getHeatmapMatrix() { return heatmapMatrix; }
    public void setHeatmapMatrix(List<List<Long>> heatmapMatrix) { this.heatmapMatrix = heatmapMatrix; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
