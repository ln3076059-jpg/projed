package com.hospital.datamining.algorithm.fpgrowth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Cơ sở mẫu điều kiện (Conditional Pattern Base) chứa các đường dẫn tiền tố
 * dẫn tới một item hậu tố cùng với trọng số xuất hiện của mỗi đường dẫn.
 */
public class ConditionalPatternBase {

    public static class WeightedPath {
        private final List<String> items;
        private final long weight;

        public WeightedPath(List<String> items, long weight) {
            this.items = Collections.unmodifiableList(items);
            this.weight = weight;
        }

        public List<String> getItems() {
            return items;
        }

        public long getWeight() {
            return weight;
        }
    }

    private final String suffixItem;
    private final List<WeightedPath> paths = new ArrayList<>();

    public ConditionalPatternBase(String suffixItem) {
        this.suffixItem = suffixItem;
    }

    public void addPath(List<String> prefixItems, long weight) {
        if (prefixItems != null && !prefixItems.isEmpty() && weight > 0) {
            paths.add(new WeightedPath(prefixItems, weight));
        }
    }

    public String getSuffixItem() {
        return suffixItem;
    }

    public List<WeightedPath> getPaths() {
        return paths;
    }

    public boolean isEmpty() {
        return paths.isEmpty();
    }
}
