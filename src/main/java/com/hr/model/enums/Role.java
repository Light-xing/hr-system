package com.hr.model.enums;

/** 系统角色枚举。 */
public enum Role {
    MANAGER("管理者"),
    HR("HR"),
    EMPLOYEE("员工");

    private final String label;

    private Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
