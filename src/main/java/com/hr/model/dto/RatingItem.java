package com.hr.model.dto;

/** 单条评级命令项。 */
public class RatingItem {
    private int empNo;
    private String grade;

    public RatingItem() {
    }

    public RatingItem(int empNo, String grade) {
        this.empNo = empNo;
        this.grade = grade;
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getGrade() { return grade; }

    public void setGrade(String grade) { this.grade = grade; }
}
