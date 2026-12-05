package com.hr.model.enums;

/** 奖励类型枚举。 */
public enum RewardType {
    CASH("特别奖励"),
    BONUS("绩效奖金"),
    STOCK("股票授予");

    private final String label;

    private RewardType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
