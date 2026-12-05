package com.hr.model.enums;

/** 绩效档位枚举。 */
public enum Bucket {
    HIGH("高"),
    MID("中"),
    LOW("低");

    private final String label;

    private Bucket(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
