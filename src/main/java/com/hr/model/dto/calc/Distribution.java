package com.hr.model.dto.calc;

import com.hr.model.enums.Bucket;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 绩效强制分布的计算结果。Map 的键是桶名（"HIGH"、"MID"、"LOW"），
 * 这样 JSP 里可以直接写 {@code ${dist.actual['HIGH']}}。
 */
public class Distribution {
    private int total;
    private Map<String, Integer> counts = new LinkedHashMap<>();
    private Map<String, BigDecimal> actual = new LinkedHashMap<>();
    private Map<String, BigDecimal> target = new LinkedHashMap<>();
    private Map<String, BigDecimal> deviation = new LinkedHashMap<>();
    private Map<String, Boolean> flagged = new LinkedHashMap<>();
    private BigDecimal tolerance;

    public Distribution() {
    }

    public boolean isFlagged(Bucket b) {
        return Boolean.TRUE.equals(flagged.get(b.name()));
    }

    public boolean isAnyFlagged() {
        return flagged.containsValue(Boolean.TRUE);
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public Map<String, Integer> getCounts() {
        return counts;
    }

    public void setCounts(Map<String, Integer> counts) {
        this.counts = counts;
    }

    public Map<String, BigDecimal> getActual() {
        return actual;
    }

    public void setActual(Map<String, BigDecimal> actual) {
        this.actual = actual;
    }

    public Map<String, BigDecimal> getTarget() {
        return target;
    }

    public void setTarget(Map<String, BigDecimal> target) {
        this.target = target;
    }

    public Map<String, BigDecimal> getDeviation() {
        return deviation;
    }

    public void setDeviation(Map<String, BigDecimal> deviation) {
        this.deviation = deviation;
    }

    public Map<String, Boolean> getFlagged() {
        return flagged;
    }

    public void setFlagged(Map<String, Boolean> flagged) {
        this.flagged = flagged;
    }

    public BigDecimal getTolerance() {
        return tolerance;
    }

    public void setTolerance(BigDecimal tolerance) {
        this.tolerance = tolerance;
    }
}
