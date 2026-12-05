package com.hr.model.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/** 薪酬实体，对应表 salary。 */
public class Salary {
    private int empNo;
    private BigDecimal baseMonthly;
    private BigDecimal monthsPerYear;
    private BigDecimal allowance;
    private int version;
    private LocalDateTime updatedAt;

    public Salary() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public BigDecimal getBaseMonthly() { return baseMonthly; }

    public void setBaseMonthly(BigDecimal baseMonthly) { this.baseMonthly = baseMonthly; }

    public BigDecimal getMonthsPerYear() { return monthsPerYear; }

    public void setMonthsPerYear(BigDecimal monthsPerYear) { this.monthsPerYear = monthsPerYear; }

    public BigDecimal getAllowance() { return allowance; }

    public void setAllowance(BigDecimal allowance) { this.allowance = allowance; }

    public int getVersion() { return version; }

    public void setVersion(int version) { this.version = version; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public BigDecimal getAnnualCash() {
        if (baseMonthly == null || monthsPerYear == null || allowance == null) {
            return BigDecimal.ZERO;
        }
        return baseMonthly.multiply(monthsPerYear)
                .add(allowance.multiply(new BigDecimal("12")))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
