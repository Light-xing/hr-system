package com.hr.model.dto.view;

import java.time.LocalDate;

/** 员工列表行视图。 */
public class EmployeeRow {
    private int empNo;
    private String name;
    private int deptId;
    private String deptName;
    private String position;
    private String levelCode;
    private LocalDate hireDate;
    private boolean infoLocked;

    public EmployeeRow() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public int getDeptId() { return deptId; }

    public void setDeptId(int deptId) { this.deptId = deptId; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getPosition() { return position; }

    public void setPosition(String position) { this.position = position; }

    public String getLevelCode() { return levelCode; }

    public void setLevelCode(String levelCode) { this.levelCode = levelCode; }

    public LocalDate getHireDate() { return hireDate; }

    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }

    public boolean isInfoLocked() { return infoLocked; }

    public void setInfoLocked(boolean infoLocked) { this.infoLocked = infoLocked; }
}
