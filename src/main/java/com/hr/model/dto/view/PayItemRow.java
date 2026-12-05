package com.hr.model.dto.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 薪酬构成列表行视图。 */
public class PayItemRow {
    private int empNo;
    private String name;
    private String deptName;
    private String position;
    private String levelCode;
    private BigDecimal allowance;
    private BigDecimal monthsPerYear;
    private int version;
    private LocalDateTime updatedAt;

    public PayItemRow() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getPosition() { return position; }

    public void setPosition(String position) { this.position = position; }

    public String getLevelCode() { return levelCode; }

    public void setLevelCode(String levelCode) { this.levelCode = levelCode; }

    public BigDecimal getAllowance() { return allowance; }

    public void setAllowance(BigDecimal allowance) { this.allowance = allowance; }

    public BigDecimal getMonthsPerYear() { return monthsPerYear; }

    public void setMonthsPerYear(BigDecimal monthsPerYear) { this.monthsPerYear = monthsPerYear; }

    public int getVersion() { return version; }

    public void setVersion(int version) { this.version = version; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
