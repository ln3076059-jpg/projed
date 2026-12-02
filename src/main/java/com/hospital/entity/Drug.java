package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "drugs")
public class Drug {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "drug_code", nullable = false, unique = true, length = 64)
    private String drugCode;

    @Column(name = "drug_name", nullable = false, length = 191)
    private String drugName;

    @Column(name = "generic_name", nullable = false, length = 191)
    private String genericName;

    @Column(name = "drug_type", length = 64)
    private String drugType = "MAIN";

    @Column(length = 64)
    private String route;

    @Column(length = 64)
    private String unit;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean active = true;

    @Column(name = "is_demo", nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean isDemo = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDrugCode() { return drugCode; }
    public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
    public String getDrugName() { return drugName; }
    public void setDrugName(String drugName) { this.drugName = drugName; }
    public String getGenericName() { return genericName; }
    public void setGenericName(String genericName) { this.genericName = genericName; }
    public String getDrugType() { return drugType; }
    public void setDrugType(String drugType) { this.drugType = drugType; }
    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Boolean getIsDemo() { return isDemo; }
    public void setIsDemo(Boolean demo) { isDemo = demo; }
}
