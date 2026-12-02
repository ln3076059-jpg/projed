package com.hospital.datamining.algorithm;

import java.util.List;

/**
 * Strategy interface chung cho các thuật toán khai phá luật kết hợp (Apriori, FP-Growth).
 */
public interface AssociationMiningAlgorithm {
    String getAlgorithmName();

    MiningResult mine(List<Transaction> transactions, MiningConfig config);
}
