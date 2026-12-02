package com.hospital.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "frequent_itemsets")
public class FrequentItemset {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mining_run_id", nullable = false)
    private Long miningRunId;

    @Column(name = "itemset_key", nullable = false, length = 191)
    private String itemsetKey;

    @Column(name = "itemset_size", nullable = false)
    private Integer itemsetSize;

    @Column(name = "support_count", nullable = false)
    private Long supportCount;

    @Column(nullable = false)
    private Double support;

    @JsonIgnore
    @OneToMany(mappedBy = "frequentItemset", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FrequentItemsetItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMiningRunId() { return miningRunId; }
    public void setMiningRunId(Long miningRunId) { this.miningRunId = miningRunId; }
    public String getItemsetKey() { return itemsetKey; }
    public void setItemsetKey(String itemsetKey) { this.itemsetKey = itemsetKey; }
    public Integer getItemsetSize() { return itemsetSize; }
    public void setItemsetSize(Integer itemsetSize) { this.itemsetSize = itemsetSize; }
    public Long getSupportCount() { return supportCount; }
    public void setSupportCount(Long supportCount) { this.supportCount = supportCount; }
    public Double getSupport() { return support; }
    public void setSupport(Double support) { this.support = support; }
    public List<FrequentItemsetItem> getItems() { return items; }
    public void setItems(List<FrequentItemsetItem> items) { this.items = items; }
}
