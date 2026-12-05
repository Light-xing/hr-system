package com.hr.model.dto;

import java.math.BigDecimal;

/** 薪酬构成调整命令。 */
public class PayItemsCmd {
    private int empNo;
    private BigDecimal allowance;
    private BigDecimal monthsPerYear;
    private String reason;
    private int expectedVersion;

    public PayItemsCmd() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public BigDecimal getAllowance() { return allowance; }

    public void setAllowance(BigDecimal allowance) { this.allowance = allowance; }

    public BigDecimal getMonthsPerYear() { return monthsPerYear; }

    public void setMonthsPerYear(BigDecimal monthsPerYear) { this.monthsPerYear = monthsPerYear; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }

    public int getExpectedVersion() { return expectedVersion; }

    public void setExpectedVersion(int expectedVersion) { this.expectedVersion = expectedVersion; }
}
