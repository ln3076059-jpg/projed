package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "raw_prescriptions")
public class RawPrescription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dataset_id", nullable = false)
    private Long datasetId;

    @Column(name = "mimic_row_id")
    private Long mimicRowId;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "hadm_id")
    private Long hadmId;

    @Column(name = "icustay_id")
    private Long icustayId;

    @Column(length = 64)
    private String startdate;

    @Column(length = 64)
    private String enddate;

    @Column(name = "drug_type", length = 64)
    private String drugType;

    @Column(length = 255)
    private String drug;

    @Column(name = "drug_name_generic", length = 255)
    private String drugNameGeneric;

    @Column(name = "drug_name_poe", length = 255)
    private String drugNamePoe;

    @Column(length = 64)
    private String ndc;

    @Column(length = 64)
    private String gsn;

    @Column(length = 64)
    private String route;

    @Column(name = "dose_val_rx", length = 64)
    private String doseValRx;

    @Column(name = "dose_unit_rx", length = 64)
    private String doseUnitRx;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }
    public Long getMimicRowId() { return mimicRowId; }
    public void setMimicRowId(Long mimicRowId) { this.mimicRowId = mimicRowId; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public Long getHadmId() { return hadmId; }
    public void setHadmId(Long hadmId) { this.hadmId = hadmId; }
    public Long getIcustayId() { return icustayId; }
    public void setIcustayId(Long icustayId) { this.icustayId = icustayId; }
    public String getStartdate() { return startdate; }
    public void setStartdate(String startdate) { this.startdate = startdate; }
    public String getEnddate() { return enddate; }
    public void setEnddate(String enddate) { this.enddate = enddate; }
    public String getDrugType() { return drugType; }
    public void setDrugType(String drugType) { this.drugType = drugType; }
    public String getDrug() { return drug; }
    public void setDrug(String drug) { this.drug = drug; }
    public String getDrugNameGeneric() { return drugNameGeneric; }
    public void setDrugNameGeneric(String drugNameGeneric) { this.drugNameGeneric = drugNameGeneric; }
    public String getDrugNamePoe() { return drugNamePoe; }
    public void setDrugNamePoe(String drugNamePoe) { this.drugNamePoe = drugNamePoe; }
    public String getNdc() { return ndc; }
    public void setNdc(String ndc) { this.ndc = ndc; }
    public String getGsn() { return gsn; }
    public void setGsn(String gsn) { this.gsn = gsn; }
    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }
    public String getDoseValRx() { return doseValRx; }
    public void setDoseValRx(String doseValRx) { this.doseValRx = doseValRx; }
    public String getDoseUnitRx() { return doseUnitRx; }
    public void setDoseUnitRx(String doseUnitRx) { this.doseUnitRx = doseUnitRx; }
}
