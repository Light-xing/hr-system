package com.hr.model.enums;

/** 薪酬变更类型枚举。 */
public enum ChangeType {
    ONBOARD("入职定薪"),
    ADJUST("调薪"),
    PROMOTION("晋升"),
    PAY_ITEMS("薪酬构成调整");

    private final String label;

    private ChangeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
