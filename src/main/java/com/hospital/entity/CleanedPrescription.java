package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cleaned_prescriptions")
public class CleanedPrescription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "preprocessing_run_id")
    private Long preprocessingRunId;

    @Column(name = "raw_id")
    private Long rawId;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "hadm_id")
    private Long hadmId;

    private LocalDateTime startdate;

    private LocalDateTime enddate;

    @Column(name = "drug_normalized", length = 191)
    private String drugNormalized;

    @Column(name = "drug_generic_std", length = 191)
    private String drugGenericStd;

    @Column(name = "drug_code", length = 64)
    private String drugCode;

    @Column(length = 64)
    private String route;

    @Column(name = "is_valid", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean isValid = true;

    @Column(name = "removal_reason", length = 191)
    private String removalReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getPreprocessingRunId() { return preprocessingRunId; }
    public void setPreprocessingRunId(Long preprocessingRunId) { this.preprocessingRunId = preprocessingRunId; }
    public Long getRawId() { return rawId; }
    public void setRawId(Long rawId) { this.rawId = rawId; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public Long getHadmId() { return hadmId; }
    public void setHadmId(Long hadmId) { this.hadmId = hadmId; }
    public LocalDateTime getStartdate() { return startdate; }
    public void setStartdate(LocalDateTime startdate) { this.startdate = startdate; }
    public LocalDateTime getEnddate() { return enddate; }
    public void setEnddate(LocalDateTime enddate) { this.enddate = enddate; }
    public String getDrugNormalized() { return drugNormalized; }
    public void setDrugNormalized(String drugNormalized) { this.drugNormalized = drugNormalized; }
    public String getDrugGenericStd() { return drugGenericStd; }
    public void setDrugGenericStd(String drugGenericStd) { this.drugGenericStd = drugGenericStd; }
    public String getDrugCode() { return drugCode; }
    public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }
    public Boolean getIsValid() { return isValid; }
    public void setIsValid(Boolean valid) { isValid = valid; }
    public String getRemovalReason() { return removalReason; }
    public void setRemovalReason(String removalReason) { this.removalReason = removalReason; }
}
