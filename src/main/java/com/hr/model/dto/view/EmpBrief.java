package com.hr.model.dto.view;

/** 员工简要信息视图。 */
public class EmpBrief {
    private int empNo;
    private String name;
    private String dept;
    private String level;

    public EmpBrief() {
    }

    public EmpBrief(int empNo, String name, String dept, String level) {
        this.empNo = empNo;
        this.name = name;
        this.dept = dept;
        this.level = level;
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDept() { return dept; }

    public void setDept(String dept) { this.dept = dept; }

    public String getLevel() { return level; }

    public void setLevel(String level) { this.level = level; }
}
