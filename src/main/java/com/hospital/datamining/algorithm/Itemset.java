package com.hospital.datamining.algorithm;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Đại diện cho một tập mục thuốc (Itemset) được sắp xếp theo thứ tự từ điển
 * cùng với tần suất xuất hiện (supportCount) và độ hỗ trợ (support).
 */
public class Itemset implements Comparable<Itemset> {
    private final SortedSet<String> items;
    private final long supportCount;
    private final double support;

    public Itemset(Collection<String> items, long supportCount, double support) {
        TreeSet<String> sorted = new TreeSet<>(items);
        this.items = Collections.unmodifiableSortedSet(sorted);
        this.supportCount = supportCount;
        this.support = support;
    }

    public SortedSet<String> getItems() {
        return items;
    }

    public int size() {
        return items.size();
    }

    public long getSupportCount() {
        return supportCount;
    }

    public double getSupport() {
        return support;
    }

    public String getKey() {
        return String.join("|", items);
    }

    @Override
    public int compareTo(Itemset other) {
        int cmp = Integer.compare(this.size(), other.size());
        if (cmp != 0) {
            return cmp;
        }
        cmp = Long.compare(other.supportCount, this.supportCount);
        if (cmp != 0) {
            return cmp;
        }
        return this.getKey().compareTo(other.getKey());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Itemset itemset)) return false;
        return Objects.equals(items, itemset.items);
    }

    @Override
    public int hashCode() {
        return Objects.hash(items);
    }

    @Override
    public String toString() {
        return items + " (count=" + supportCount + ", support=" + String.format("%.4f", support) + ")";
    }
}
