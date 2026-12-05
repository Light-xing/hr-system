package com.hr.model.enums;

/** 职级序列枚举。 */
public enum Track {
    P("专业序列"),
    M("管理序列");

    private final String label;

    private Track(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
