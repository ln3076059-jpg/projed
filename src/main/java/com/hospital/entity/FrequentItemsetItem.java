package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "frequent_itemset_items")
public class FrequentItemsetItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "frequent_itemset_id", nullable = false)
    private FrequentItemset frequentItemset;

    @Column(name = "drug_code", nullable = false, length = 64)
    private String drugCode;

    @Column(name = "drug_name", nullable = false, length = 191)
    private String drugName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public FrequentItemset getFrequentItemset() { return frequentItemset; }
    public void setFrequentItemset(FrequentItemset frequentItemset) { this.frequentItemset = frequentItemset; }
    public String getDrugCode() { return drugCode; }
    public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
    public String getDrugName() { return drugName; }
    public void setDrugName(String drugName) { this.drugName = drugName; }
}
