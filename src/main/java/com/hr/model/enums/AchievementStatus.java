package com.hr.model.enums;

/** 绩效成果确认状态枚举。 */
public enum AchievementStatus {
    PENDING("待确认"),
    CONFIRMED("已确认"),
    REJECTED("已驳回");

    private final String label;

    private AchievementStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
