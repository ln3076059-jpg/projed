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

    // P1 Advanced EDA Fields
    private long patientsInRawCohort;
    private long admissionsInRawCohort;
    private double duplicateRatePercent;
    private long rareDrugCount;
    private double rareDrugRatePercent;
    private Map<String, Double> drugsPerPatientStats;
    private Map<String, Double> drugsPerAdmissionStats;
    private Map<String, Double> txLengthStats;
    private List<NameCountDto> drugTypeDist;
    private List<NameCountDto> routeDist;
    private List<NameCountDto> drugByDiagnosisGroup;
    private Map<String, Object> beforeAfterStats;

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
    public long getPatientsInRawCohort() { return patientsInRawCohort; }
    public void setPatientsInRawCohort(long patientsInRawCohort) { this.patientsInRawCohort = patientsInRawCohort; }
    public long getAdmissionsInRawCohort() { return admissionsInRawCohort; }
    public void setAdmissionsInRawCohort(long admissionsInRawCohort) { this.admissionsInRawCohort = admissionsInRawCohort; }
    public double getDuplicateRatePercent() { return duplicateRatePercent; }
    public void setDuplicateRatePercent(double duplicateRatePercent) { this.duplicateRatePercent = duplicateRatePercent; }
    public long getRareDrugCount() { return rareDrugCount; }
    public void setRareDrugCount(long rareDrugCount) { this.rareDrugCount = rareDrugCount; }
    public double getRareDrugRatePercent() { return rareDrugRatePercent; }
    public void setRareDrugRatePercent(double rareDrugRatePercent) { this.rareDrugRatePercent = rareDrugRatePercent; }
    public Map<String, Double> getDrugsPerPatientStats() { return drugsPerPatientStats; }
    public void setDrugsPerPatientStats(Map<String, Double> drugsPerPatientStats) { this.drugsPerPatientStats = drugsPerPatientStats; }
    public Map<String, Double> getDrugsPerAdmissionStats() { return drugsPerAdmissionStats; }
    public void setDrugsPerAdmissionStats(Map<String, Double> drugsPerAdmissionStats) { this.drugsPerAdmissionStats = drugsPerAdmissionStats; }
    public Map<String, Double> getTxLengthStats() { return txLengthStats; }
    public void setTxLengthStats(Map<String, Double> txLengthStats) { this.txLengthStats = txLengthStats; }
    public List<NameCountDto> getDrugTypeDist() { return drugTypeDist; }
    public void setDrugTypeDist(List<NameCountDto> drugTypeDist) { this.drugTypeDist = drugTypeDist; }
    public List<NameCountDto> getRouteDist() { return routeDist; }
    public void setRouteDist(List<NameCountDto> routeDist) { this.routeDist = routeDist; }
    public List<NameCountDto> getDrugByDiagnosisGroup() { return drugByDiagnosisGroup; }
    public void setDrugByDiagnosisGroup(List<NameCountDto> drugByDiagnosisGroup) { this.drugByDiagnosisGroup = drugByDiagnosisGroup; }
    public Map<String, Object> getBeforeAfterStats() { return beforeAfterStats; }
    public void setBeforeAfterStats(Map<String, Object> beforeAfterStats) { this.beforeAfterStats = beforeAfterStats; }
}
