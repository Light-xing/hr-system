package com.hr.model.enums;

/** 时间轴事件类型枚举。 */
public enum TimelineKind {
    WORK("曾经就职"),
    HIRE("入职"),
    RAISE("调薪"),
    PROMOTION("晋升"),
    RATING("绩效"),
    REWARD("奖励"),
    ANNIV("司龄周年");

    private final String label;

    private TimelineKind(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
