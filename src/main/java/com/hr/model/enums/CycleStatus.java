package com.hr.model.enums;

/** 绩效周期状态枚举。 */
public enum CycleStatus {
    OPEN("开放"),
    CALIBRATING("校准中"),
    CLOSED("已关闭");

    private final String label;

    private CycleStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean canMoveTo(CycleStatus next) {
        return (this == OPEN && next == CALIBRATING)
                || (this == CALIBRATING && next == CLOSED);
    }
}
