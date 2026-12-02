package com.hospital.datamining.algorithm.fpgrowth;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Nút trên cây tiền tố FP-Tree lưu trữ tên item, tần suất tích lũy,
 * tham chiếu nút cha, các nút con và liên kết ngang (nodeLink) tới nút cùng tên tiếp theo.
 */
public class FPNode {
    private final String item;
    private long count;
    private final FPNode parent;
    private final Map<String, FPNode> children = new LinkedHashMap<>();
    private FPNode nodeLink;

    public FPNode(String item, long count, FPNode parent) {
        this.item = item;
        this.count = count;
        this.parent = parent;
    }

    public String getItem() {
        return item;
    }

    public long getCount() {
        return count;
    }

    public void incrementCount(long delta) {
        this.count += delta;
    }

    public FPNode getParent() {
        return parent;
    }

    public Map<String, FPNode> getChildren() {
        return children;
    }

    public FPNode getChild(String itemName) {
        return children.get(itemName);
    }

    public void addChild(FPNode child) {
        children.put(child.getItem(), child);
    }

    public FPNode getNodeLink() {
        return nodeLink;
    }

    public void setNodeLink(FPNode nodeLink) {
        this.nodeLink = nodeLink;
    }

    public boolean isRoot() {
        return item == null;
    }
}
