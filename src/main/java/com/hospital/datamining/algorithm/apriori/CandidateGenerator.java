package com.hospital.datamining.algorithm.apriori;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Bộ sinh tập ứng viên C_k từ tập phổ biến L_{k-1} và cắt tỉa theo tính chất Apriori
 * (mọi tập con kích thước k-1 của một tập phổ biến đều phải phổ biến).
 */
public class CandidateGenerator {

    public List<SortedSet<String>> generateCandidates(List<SortedSet<String>> prevFrequent, int k) {
        List<SortedSet<String>> candidates = new ArrayList<>();
        if (prevFrequent == null || prevFrequent.isEmpty() || k < 2) {
            return candidates;
        }

        Set<SortedSet<String>> prevSet = new HashSet<>(prevFrequent);
        List<List<String>> orderedPrev = new ArrayList<>(prevFrequent.size());
        for (SortedSet<String> itemset : prevFrequent) {
            orderedPrev.add(new ArrayList<>(itemset));
        }

        int n = orderedPrev.size();
        for (int i = 0; i < n; i++) {
            List<String> a = orderedPrev.get(i);
            for (int j = i + 1; j < n; j++) {
                List<String> b = orderedPrev.get(j);
                if (!sharePrefix(a, b, k - 2)) {
                    break;
                }
                String lastA = a.get(k - 2);
                String lastB = b.get(k - 2);
                if (lastA.compareTo(lastB) < 0) {
                    SortedSet<String> candidate = new TreeSet<>(a);
                    candidate.add(lastB);
                    if (hasAllFrequentSubsets(candidate, prevSet)) {
                        candidates.add(candidate);
                    }
                }
            }
        }
        return candidates;
    }

    private boolean sharePrefix(List<String> a, List<String> b, int prefixLen) {
        for (int idx = 0; idx < prefixLen; idx++) {
            if (!a.get(idx).equals(b.get(idx))) {
                return false;
            }
        }
        return true;
    }

    private boolean hasAllFrequentSubsets(SortedSet<String> candidate, Set<SortedSet<String>> prevSet) {
        List<String> list = new ArrayList<>(candidate);
        for (int skip = 0; skip < list.size(); skip++) {
            SortedSet<String> subset = new TreeSet<>();
            for (int idx = 0; idx < list.size(); idx++) {
                if (idx != skip) {
                    subset.add(list.get(idx));
                }
            }
            if (!prevSet.contains(subset)) {
                return false;
            }
        }
        return true;
    }
}
