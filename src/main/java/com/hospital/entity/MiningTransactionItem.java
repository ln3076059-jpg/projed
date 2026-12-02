package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "mining_transaction_items")
public class MiningTransactionItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false)
    private MiningTransaction transaction;

    @Column(name = "drug_mapping_id")
    private Long drugMappingId;

    @Column(name = "drug_code", nullable = false, length = 64)
    private String drugCode;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public MiningTransaction getTransaction() { return transaction; }
    public void setTransaction(MiningTransaction transaction) { this.transaction = transaction; }
    public Long getDrugMappingId() { return drugMappingId; }
    public void setDrugMappingId(Long drugMappingId) { this.drugMappingId = drugMappingId; }
    public String getDrugCode() { return drugCode; }
    public void setDrugCode(String drugCode) { this.drugCode = drugCode; }
}
