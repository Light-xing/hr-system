package com.hr.model.enums;

/** 员工在职状态枚举。 */
public enum EmpStatus {
    ACTIVE("在职"),
    RESIGNED("已离职");

    private final String label;

    private EmpStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
