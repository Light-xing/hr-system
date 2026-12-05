package com.hr.model.enums;

/** 性别枚举。 */
public enum Gender {
    M("男"),
    F("女");

    private final String label;

    private Gender(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
