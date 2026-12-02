package com.hospital.datamining.algorithm.apriori;

import com.hospital.datamining.algorithm.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;

/**
 * Bộ đếm tần suất xuất hiện (supportCount) cho các tập ứng viên trên tập giao dịch.
 * Sử dụng chỉ mục theo item neo (anchor item) để giảm số phép kiểm tra tập con.
 */
public class SupportCalculator {

    public Map<String, Long> countSingleItems(List<Transaction> transactions) {
        Map<String, Long> counts = new HashMap<>();
        if (transactions == null) {
            return counts;
        }
        for (Transaction tx : transactions) {
            for (String item : tx.getItems()) {
                counts.merge(item, 1L, Long::sum);
            }
        }
        return counts;
    }

    public Map<SortedSet<String>, Long> countCandidates(
            List<Transaction> transactions,
            List<SortedSet<String>> candidates) {
        Map<SortedSet<String>, Long> counts = new HashMap<>();
        if (transactions == null || transactions.isEmpty() || candidates == null || candidates.isEmpty()) {
            return counts;
        }

        int k = candidates.get(0).size();
        // Lập chỉ mục các ứng viên theo item cuối cùng (thường ít phổ biến hơn) để lọc nhanh
        Map<String, List<SortedSet<String>>> byAnchor = new HashMap<>();
        for (SortedSet<String> candidate : candidates) {
            counts.put(candidate, 0L);
            String anchor = candidate.last();
            byAnchor.computeIfAbsent(anchor, key -> new ArrayList<>()).add(candidate);
        }

        for (Transaction tx : transactions) {
            Set<String> txItems = tx.getItems();
            if (txItems.size() < k) {
                continue;
            }
            for (String item : txItems) {
                List<SortedSet<String>> linked = byAnchor.getOrDefault(item, Collections.emptyList());
                for (SortedSet<String> candidate : linked) {
                    if (txItems.containsAll(candidate)) {
                        counts.merge(candidate, 1L, Long::sum);
                    }
                }
            }
        }
        return counts;
    }
}
