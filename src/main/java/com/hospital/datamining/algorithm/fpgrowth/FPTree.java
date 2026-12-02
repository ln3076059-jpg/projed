package com.hospital.datamining.algorithm.fpgrowth;

import com.hospital.datamining.algorithm.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cấu trúc dữ liệu FP-Tree nén toàn bộ tập giao dịch theo tiền tố phổ biến.
 */
public class FPTree {
    private final FPNode root = new FPNode(null, 0L, null);
    private final HeaderTable headerTable = new HeaderTable();

    public static FPTree buildFromTransactions(List<Transaction> transactions, long minRequiredCount) {
        Map<String, Long> freqMap = new HashMap<>();
        for (Transaction tx : transactions) {
            for (String item : tx.getItems()) {
                freqMap.merge(item, 1L, Long::sum);
            }
        }

        List<Map.Entry<String, Long>> frequentItems = filterAndSortItems(freqMap, minRequiredCount);
        FPTree tree = new FPTree();
        if (frequentItems.isEmpty()) {
            return tree;
        }
        tree.headerTable.registerOrderedItems(frequentItems);

        Map<String, Integer> rank = buildRankMap(frequentItems);
        for (Transaction tx : transactions) {
            List<String> orderedTx = new ArrayList<>();
            for (String item : tx.getItems()) {
                if (rank.containsKey(item)) {
                    orderedTx.add(item);
                }
            }
            if (!orderedTx.isEmpty()) {
                orderedTx.sort(Comparator.comparingInt(rank::get));
                tree.insertPath(orderedTx, 1L);
            }
        }
        return tree;
    }

    public static FPTree buildFromConditionalBase(ConditionalPatternBase base, long minRequiredCount) {
        Map<String, Long> freqMap = new HashMap<>();
        for (ConditionalPatternBase.WeightedPath path : base.getPaths()) {
            for (String item : path.getItems()) {
                freqMap.merge(item, path.getWeight(), Long::sum);
            }
        }

        List<Map.Entry<String, Long>> frequentItems = filterAndSortItems(freqMap, minRequiredCount);
        FPTree tree = new FPTree();
        if (frequentItems.isEmpty()) {
            return tree;
        }
        tree.headerTable.registerOrderedItems(frequentItems);

        Map<String, Integer> rank = buildRankMap(frequentItems);
        for (ConditionalPatternBase.WeightedPath path : base.getPaths()) {
            List<String> orderedPath = new ArrayList<>();
            for (String item : path.getItems()) {
                if (rank.containsKey(item)) {
                    orderedPath.add(item);
                }
            }
            if (!orderedPath.isEmpty()) {
                orderedPath.sort(Comparator.comparingInt(rank::get));
                tree.insertPath(orderedPath, path.getWeight());
            }
        }
        return tree;
    }

    public ConditionalPatternBase extractConditionalPatternBase(String targetItem) {
        ConditionalPatternBase base = new ConditionalPatternBase(targetItem);
        HeaderTable.Entry entry = headerTable.getEntry(targetItem);
        if (entry == null) {
            return base;
        }

        FPNode current = entry.getHead();
        while (current != null) {
            long weight = current.getCount();
            List<String> prefix = new ArrayList<>();
            FPNode parent = current.getParent();
            while (parent != null && !parent.isRoot()) {
                prefix.add(parent.getItem());
                parent = parent.getParent();
            }
            if (!prefix.isEmpty()) {
                Collections.reverse(prefix);
                base.addPath(prefix, weight);
            }
            current = current.getNodeLink();
        }
        return base;
    }

    private void insertPath(List<String> orderedItems, long weight) {
        FPNode current = root;
        for (String item : orderedItems) {
            FPNode child = current.getChild(item);
            if (child == null) {
                child = new FPNode(item, weight, current);
                current.addChild(child);
                headerTable.linkNode(child);
            } else {
                child.incrementCount(weight);
            }
            current = child;
        }
    }

    private static List<Map.Entry<String, Long>> filterAndSortItems(Map<String, Long> freqMap, long minRequiredCount) {
        List<Map.Entry<String, Long>> list = new ArrayList<>();
        for (Map.Entry<String, Long> entry : freqMap.entrySet()) {
            if (entry.getValue() >= minRequiredCount) {
                list.add(entry);
            }
        }
        list.sort((a, b) -> {
            int cmp = Long.compare(b.getValue(), a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
        });
        return list;
    }

    private static Map<String, Integer> buildRankMap(List<Map.Entry<String, Long>> orderedItems) {
        Map<String, Integer> rank = new HashMap<>();
        for (int i = 0; i < orderedItems.size(); i++) {
            rank.put(orderedItems.get(i).getKey(), i);
        }
        return rank;
    }

    public HeaderTable getHeaderTable() {
        return headerTable;
    }

    public boolean isEmpty() {
        return headerTable.isEmpty();
    }
}
