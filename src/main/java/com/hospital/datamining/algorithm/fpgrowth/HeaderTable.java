package com.hospital.datamining.algorithm.fpgrowth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bảng Header Table của FP-Tree lưu các item đạt ngưỡng hỗ trợ theo thứ tự giảm dần,
 * tổng supportCount của từng item và con trỏ đầu/cuối chuỗi nodeLink.
 */
public class HeaderTable {

    public static class Entry {
        private final String item;
        private long supportCount;
        private FPNode head;
        private FPNode tail;

        public Entry(String item, long supportCount) {
            this.item = item;
            this.supportCount = supportCount;
        }

        public String getItem() {
            return item;
        }

        public long getSupportCount() {
            return supportCount;
        }

        public FPNode getHead() {
            return head;
        }

        public void linkNode(FPNode node) {
            if (head == null) {
                head = node;
                tail = node;
            } else {
                tail.setNodeLink(node);
                tail = node;
            }
        }
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public void registerOrderedItems(List<Map.Entry<String, Long>> orderedItems) {
        for (Map.Entry<String, Long> itemEntry : orderedItems) {
            entries.put(itemEntry.getKey(), new Entry(itemEntry.getKey(), itemEntry.getValue()));
        }
    }

    public void linkNode(FPNode node) {
        Entry entry = entries.get(node.getItem());
        if (entry != null) {
            entry.linkNode(node);
        }
    }

    public Entry getEntry(String item) {
        return entries.get(item);
    }

    public boolean contains(String item) {
        return entries.containsKey(item);
    }

    public List<Entry> getEntriesBottomUp() {
        List<Entry> list = new ArrayList<>(entries.values());
        Collections.reverse(list);
        return list;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
