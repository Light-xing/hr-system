package com.hr.model.dto.view;

import com.hr.model.enums.Bucket;
import com.hr.model.enums.CrZone;
import java.math.BigDecimal;

/** 调薪候选人行视图。 */
public class CandidateRow {
    private int empNo;
    private String name;
    private int deptId;
    private String deptName;
    private String position;
    private String levelCode;
    private BigDecimal baseMonthly;
    private BigDecimal cr;
    private CrZone crZone;
    private String grade;
    private String gradeLabel;
    private Bucket bucket;
    private BigDecimal suggestMin;
    private BigDecimal suggestMax;

    public CandidateRow() {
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

    public BigDecimal getBaseMonthly() { return baseMonthly; }

    public void setBaseMonthly(BigDecimal baseMonthly) { this.baseMonthly = baseMonthly; }

    public BigDecimal getCr() { return cr; }

    public void setCr(BigDecimal cr) { this.cr = cr; }

    public CrZone getCrZone() { return crZone; }

    public void setCrZone(CrZone crZone) { this.crZone = crZone; }

    public String getGrade() { return grade; }

    public void setGrade(String grade) { this.grade = grade; }

    public String getGradeLabel() { return gradeLabel; }

    public void setGradeLabel(String gradeLabel) { this.gradeLabel = gradeLabel; }

    public Bucket getBucket() { return bucket; }

    public void setBucket(Bucket bucket) { this.bucket = bucket; }

    public BigDecimal getSuggestMin() { return suggestMin; }

    public void setSuggestMin(BigDecimal suggestMin) { this.suggestMin = suggestMin; }

    public BigDecimal getSuggestMax() { return suggestMax; }

    public void setSuggestMax(BigDecimal suggestMax) { this.suggestMax = suggestMax; }
}
