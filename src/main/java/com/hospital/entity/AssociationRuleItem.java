package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "association_rule_items")
public class AssociationRuleItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private AssociationRuleEntity rule;

    @Column(name = "role_type", nullable = false, length = 20)
    private String roleType;

    @Column(name = "drug_code", nullable = false, length = 64)
    private String drugCode;

    @Column(name = "drug_name", nullable = false, length = 191)
    private String drugName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AssociationRuleEntity getRule() { return rule; }
    public void setRule(AssociationRuleEntity rule) { this.rule = rule; }
    public String getRoleType() { return roleType; }
    public void setRoleType(String roleType) { this.roleType = roleType; }
    public String getDrugCode() { return drugCode; }
    public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
    public String getDrugName() { return drugName; }
    public void setDrugName(String drugName) { this.drugName = drugName; }
}
