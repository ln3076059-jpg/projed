package com.hospital.datamining.algorithm;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Luật kết hợp dạng Antecedent (X) -> Consequent (Y) với đầy đủ các chỉ số đánh giá.
 */
public class AssociationRule implements Comparable<AssociationRule> {
    private final SortedSet<String> antecedent;
    private final SortedSet<String> consequent;
    private final long supportCount;
    private final double support;
    private final double confidence;
    private final double lift;
    private final double leverage;
    private final double conviction;

    public AssociationRule(
            Collection<String> antecedent,
            Collection<String> consequent,
            long supportCount,
            double support,
            double confidence,
            double lift,
            double leverage,
            double conviction) {
        this.antecedent = Collections.unmodifiableSortedSet(new TreeSet<>(antecedent));
        this.consequent = Collections.unmodifiableSortedSet(new TreeSet<>(consequent));
        this.supportCount = supportCount;
        this.support = support;
        this.confidence = confidence;
        this.lift = lift;
        this.leverage = leverage;
        this.conviction = conviction;
    }

    public SortedSet<String> getAntecedent() {
        return antecedent;
    }

    public SortedSet<String> getConsequent() {
        return consequent;
    }

    public String getAntecedentKey() {
        return String.join("|", antecedent);
    }

    public String getConsequentKey() {
        return String.join("|", consequent);
    }

    public long getSupportCount() {
        return supportCount;
    }

    public double getSupport() {
        return support;
    }

    public double getConfidence() {
        return confidence;
    }

    public double getLift() {
        return lift;
    }

    public double getLeverage() {
        return leverage;
    }

    public double getConviction() {
        return conviction;
    }

    @Override
    public int compareTo(AssociationRule other) {
        int cmp = Double.compare(other.lift, this.lift);
        if (cmp != 0) return cmp;
        cmp = Double.compare(other.confidence, this.confidence);
        if (cmp != 0) return cmp;
        cmp = Long.compare(other.supportCount, this.supportCount);
        if (cmp != 0) return cmp;
        cmp = this.getAntecedentKey().compareTo(other.getAntecedentKey());
        if (cmp != 0) return cmp;
        return this.getConsequentKey().compareTo(other.getConsequentKey());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AssociationRule that)) return false;
        return Objects.equals(antecedent, that.antecedent) && Objects.equals(consequent, that.consequent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(antecedent, consequent);
    }
}
