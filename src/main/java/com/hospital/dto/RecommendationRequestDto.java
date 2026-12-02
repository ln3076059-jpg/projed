package com.hospital.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class RecommendationRequestDto {
    @NotEmpty(message = "Vui lòng chọn ít nhất một thuốc đầu vào")
    private List<String> selectedDrugs;

    private Long miningRunId;
    private int limit = 10;

    public List<String> getSelectedDrugs() { return selectedDrugs; }
    public void setSelectedDrugs(List<String> selectedDrugs) { this.selectedDrugs = selectedDrugs; }
    public Long getMiningRunId() { return miningRunId; }
    public void setMiningRunId(Long miningRunId) { this.miningRunId = miningRunId; }
    public int getLimit() { return limit; }
    public void setLimit(int limit) { this.limit = limit; }
}
