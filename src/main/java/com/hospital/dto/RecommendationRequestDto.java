package com.hospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class RecommendationRequestDto {
    @NotEmpty(message = "Vui lòng chọn ít nhất một thuốc đầu vào")
    private List<String> selectedDrugs;

    private Long miningRunId;

    @Min(1)
    @Max(30)
    private int limit = 10;

    private boolean singleConsequentOnly = false;
    private String rankingStrategy = "LIFT_X_CONF";

    public List<String> getSelectedDrugs() { return selectedDrugs; }
    public void setSelectedDrugs(List<String> selectedDrugs) { this.selectedDrugs = selectedDrugs; }
    public Long getMiningRunId() { return miningRunId; }
    public void setMiningRunId(Long miningRunId) { this.miningRunId = miningRunId; }
    public int getLimit() { return limit; }
    public void setLimit(int limit) { this.limit = limit; }
    public boolean isSingleConsequentOnly() { return singleConsequentOnly; }
    public void setSingleConsequentOnly(boolean singleConsequentOnly) { this.singleConsequentOnly = singleConsequentOnly; }
    public String getRankingStrategy() { return rankingStrategy; }
    public void setRankingStrategy(String rankingStrategy) { this.rankingStrategy = rankingStrategy; }
}
