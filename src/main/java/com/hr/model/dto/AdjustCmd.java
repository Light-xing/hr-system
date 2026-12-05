package com.hr.model.dto;

import java.math.BigDecimal;

/** 调薪命令。 */
public class AdjustCmd {
    private int empNo;
    private BigDecimal newBase;
    private String newLevel;
    private String reason;
    private int expectedVersion;

    public AdjustCmd() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public BigDecimal getNewBase() { return newBase; }

    public void setNewBase(BigDecimal newBase) { this.newBase = newBase; }

    public String getNewLevel() { return newLevel; }

    public void setNewLevel(String newLevel) { this.newLevel = newLevel; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }

    public int getExpectedVersion() { return expectedVersion; }

    public void setExpectedVersion(int expectedVersion) { this.expectedVersion = expectedVersion; }
}
