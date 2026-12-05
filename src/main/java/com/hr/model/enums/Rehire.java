package com.hr.model.enums;

/** 回聘意见枚举。 */
public enum Rehire {
    YES("可回聘"),
    NO("不可回聘"),
    TBD("待定");

    private final String label;

    private Rehire(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
