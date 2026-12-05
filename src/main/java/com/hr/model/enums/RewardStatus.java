package com.hr.model.enums;

/** 奖励状态枚举。 */
public enum RewardStatus {
    DRAFT("草稿"),
    GRANTED("已发放"),
    CANCELLED("已作废");

    private final String label;

    private RewardStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
