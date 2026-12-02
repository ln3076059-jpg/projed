package com.hospital.datamining.algorithm;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Đại diện cho một giao dịch kê đơn (một đợt nhập viện hoặc một cửa sổ thời gian)
 * chứa tập các mã thuốc duy nhất.
 */
public class Transaction {
    private final String transactionId;
    private final Long subjectId;
    private final Long hadmId;
    private final String splitSet;
    private final Set<String> items;

    public Transaction(String transactionId, Collection<String> items) {
        this(transactionId, null, null, "UNASSIGNED", items);
    }

    public Transaction(String transactionId, Long subjectId, Long hadmId, String splitSet, Collection<String> items) {
        this.transactionId = transactionId;
        this.subjectId = subjectId;
        this.hadmId = hadmId;
        this.splitSet = splitSet;
        LinkedHashSet<String> deduplicated = new LinkedHashSet<>();
        if (items != null) {
            for (String item : items) {
                if (item != null) {
                    String trimmed = item.trim();
                    if (!trimmed.isEmpty()) {
                        deduplicated.add(trimmed);
                    }
                }
            }
        }
        this.items = Collections.unmodifiableSet(deduplicated);
    }

    public String getTransactionId() {
        return transactionId;
    }

    public Long getSubjectId() {
        return subjectId;
    }

    public Long getHadmId() {
        return hadmId;
    }

    public String getSplitSet() {
        return splitSet;
    }

    public Set<String> getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
