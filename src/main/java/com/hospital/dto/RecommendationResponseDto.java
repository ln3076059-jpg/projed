package com.hospital.dto;

import java.util.ArrayList;
import java.util.List;

public class RecommendationResponseDto {
    private String modelVersion;
    private String algorithmName;
    private String datasetSource;
    private Long miningRunId;
    private boolean experimentalMode;
    private Double validationF1At5;
    private Double testF1At5;
    private List<String> inputDrugs = new ArrayList<>();
    private List<String> unmappedDrugs = new ArrayList<>();
    private List<RecommendationItemDto> recommendations = new ArrayList<>();
    private String message;
    private String clinicalDisclaimer;

    public static class RecommendationItemDto {
        private String drugCode;
        private String drugName;
        private String matchedRule;
        private int antecedentSize;
        private int consequentSize;
        private double support;
        private double confidence;
        private double lift;
        private long supportCount;
        private double score;
        private String evidenceStatus;
        private String validationEvidenceStatus;
        private String testEvidenceStatus;
        private Double validationConfidence;
        private Double validationLift;
        private List<String> interactionWarnings = new ArrayList<>();

        public String getDrugCode() { return drugCode; }
        public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
        public String getDrugName() { return drugName; }
        public void setDrugName(String drugName) { this.drugName = drugName; }
        public String getMatchedRule() { return matchedRule; }
        public void setMatchedRule(String matchedRule) { this.matchedRule = matchedRule; }
        public int getAntecedentSize() { return antecedentSize; }
        public void setAntecedentSize(int antecedentSize) { this.antecedentSize = antecedentSize; }
        public int getConsequentSize() { return consequentSize; }
        public void setConsequentSize(int consequentSize) { this.consequentSize = consequentSize; }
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
        public String getValidationEvidenceStatus() { return validationEvidenceStatus; }
        public void setValidationEvidenceStatus(String validationEvidenceStatus) { this.validationEvidenceStatus = validationEvidenceStatus; }
        public String getTestEvidenceStatus() { return testEvidenceStatus; }
        public void setTestEvidenceStatus(String testEvidenceStatus) { this.testEvidenceStatus = testEvidenceStatus; }
        public Double getValidationConfidence() { return validationConfidence; }
        public void setValidationConfidence(Double validationConfidence) { this.validationConfidence = validationConfidence; }
        public Double getValidationLift() { return validationLift; }
        public void setValidationLift(Double validationLift) { this.validationLift = validationLift; }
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
    public boolean isExperimentalMode() { return experimentalMode; }
    public void setExperimentalMode(boolean experimentalMode) { this.experimentalMode = experimentalMode; }
    public Double getValidationF1At5() { return validationF1At5; }
    public void setValidationF1At5(Double validationF1At5) { this.validationF1At5 = validationF1At5; }
    public Double getTestF1At5() { return testF1At5; }
    public void setTestF1At5(Double testF1At5) { this.testF1At5 = testF1At5; }
    public List<String> getInputDrugs() { return inputDrugs; }
    public void setInputDrugs(List<String> inputDrugs) { this.inputDrugs = inputDrugs; }
    public List<String> getUnmappedDrugs() { return unmappedDrugs; }
    public void setUnmappedDrugs(List<String> unmappedDrugs) { this.unmappedDrugs = unmappedDrugs; }
    public List<RecommendationItemDto> getRecommendations() { return recommendations; }
    public void setRecommendations(List<RecommendationItemDto> recommendations) { this.recommendations = recommendations; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getClinicalDisclaimer() { return clinicalDisclaimer; }
    public void setClinicalDisclaimer(String clinicalDisclaimer) { this.clinicalDisclaimer = clinicalDisclaimer; }
}
