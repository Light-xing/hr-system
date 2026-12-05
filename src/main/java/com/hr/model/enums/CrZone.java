package com.hr.model.enums;

import java.math.BigDecimal;

/** 薪酬比率区间枚举。 */
public enum CrZone {
    LOW("低"),
    MID("中"),
    HIGH("高");

    private final String label;

    private CrZone(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static CrZone of(BigDecimal cr) {
        if (cr == null) {
            throw new IllegalArgumentException("cr 不能为空");
        }
        if (cr.compareTo(new BigDecimal("0.90")) < 0) {
            return LOW;
        }
        if (cr.compareTo(new BigDecimal("1.10")) > 0) {
            return HIGH;
        }
        return MID;
    }
}
