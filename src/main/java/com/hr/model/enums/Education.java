package com.hr.model.enums;

/** 学历枚举。 */
public enum Education {
    COLLEGE("大专"),
    BACHELOR("本科"),
    MASTER("硕士"),
    DOCTOR("博士"),
    OTHER("其他");

    private final String label;

    private Education(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
