package com.hospital.dto;

import java.util.List;

public class RecommendationResponseDto {
    private String modelVersion;
    private String algorithmName;
    private String datasetSource;
    private Long miningRunId;
    private List<String> inputDrugs;
    private List<RecommendationItemDto> recommendations;
    private String message;
    private String clinicalDisclaimer;

    public static class RecommendationItemDto {
        private String drugCode;
        private String drugName;
        private String matchedRule;
        private double support;
        private double confidence;
        private double lift;
        private long supportCount;
        private double score;
        private String evidenceStatus;
        private List<String> interactionWarnings;

        public String getDrugCode() { return drugCode; }
        public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
        public String getDrugName() { return drugName; }
        public void setDrugName(String drugName) { this.drugName = drugName; }
        public String getMatchedRule() { return matchedRule; }
        public void setMatchedRule(String matchedRule) { this.matchedRule = matchedRule; }
        public double getSupport() { return support; }
        public void setSupport(double support) { this.support = support; }
        public double getConfidence() { return confidence; }
        public void setConfidence(double confidence) { this.confidence = confidence; }
        public double getLift() { return lift; }
        public void setLift(double lift) { this.lift = lift; }
        public long getSupportCount() { return supportCount; }
        public void setSupportCount(long supportCount) { this.supportCount = supportCount; }
        public double getScore() { return score; }
        public void setScore(double score) { this.score = score; }
        public String getEvidenceStatus() { return evidenceStatus; }
        public void setEvidenceStatus(String evidenceStatus) { this.evidenceStatus = evidenceStatus; }
        public List<String> getInteractionWarnings() { return interactionWarnings; }
        public void setInteractionWarnings(List<String> interactionWarnings) { this.interactionWarnings = interactionWarnings; }
    }

    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
    public String getAlgorithmName() { return algorithmName; }
    public void setAlgorithmName(String algorithmName) { this.algorithmName = algorithmName; }
    public String getDatasetSource() { return datasetSource; }
    public void setDatasetSource(String datasetSource) { this.datasetSource = datasetSource; }
    public Long getMiningRunId() { return miningRunId; }
    public void setMiningRunId(Long miningRunId) { this.miningRunId = miningRunId; }
    public List<String> getInputDrugs() { return inputDrugs; }
    public void setInputDrugs(List<String> inputDrugs) { this.inputDrugs = inputDrugs; }
    public List<RecommendationItemDto> getRecommendations() { return recommendations; }
    public void setRecommendations(List<RecommendationItemDto> recommendations) { this.recommendations = recommendations; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getClinicalDisclaimer() { return clinicalDisclaimer; }
    public void setClinicalDisclaimer(String clinicalDisclaimer) { this.clinicalDisclaimer = clinicalDisclaimer; }
}
