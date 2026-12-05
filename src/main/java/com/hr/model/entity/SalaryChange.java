package com.hr.model.entity;

import com.hr.model.enums.ChangeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 薪酬变更记录实体，对应表 salary_change。 */
public class SalaryChange {
    private int id;
    private int empNo;
    private ChangeType changeType;
    private Integer cycleId;
    private BigDecimal oldBase;
    private BigDecimal newBase;
    private String oldLevel;
    private String newLevel;
    private BigDecimal oldAllowance;
    private BigDecimal newAllowance;
    private BigDecimal oldMonths;
    private BigDecimal newMonths;
    private BigDecimal raisePct;
    private String reason;
    private int operatorEmpNo;
    private LocalDate effectiveDate;
    private LocalDateTime createdAt;

    public SalaryChange() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public ChangeType getChangeType() { return changeType; }

    public void setChangeType(ChangeType changeType) { this.changeType = changeType; }

    public Integer getCycleId() { return cycleId; }

    public void setCycleId(Integer cycleId) { this.cycleId = cycleId; }

    public BigDecimal getOldBase() { return oldBase; }

    public void setOldBase(BigDecimal oldBase) { this.oldBase = oldBase; }

    public BigDecimal getNewBase() { return newBase; }

    public void setNewBase(BigDecimal newBase) { this.newBase = newBase; }

    public String getOldLevel() { return oldLevel; }

    public void setOldLevel(String oldLevel) { this.oldLevel = oldLevel; }

    public String getNewLevel() { return newLevel; }

    public void setNewLevel(String newLevel) { this.newLevel = newLevel; }

    public BigDecimal getOldAllowance() { return oldAllowance; }

    public void setOldAllowance(BigDecimal oldAllowance) { this.oldAllowance = oldAllowance; }

    public BigDecimal getNewAllowance() { return newAllowance; }

    public void setNewAllowance(BigDecimal newAllowance) { this.newAllowance = newAllowance; }

    public BigDecimal getOldMonths() { return oldMonths; }

    public void setOldMonths(BigDecimal oldMonths) { this.oldMonths = oldMonths; }

    public BigDecimal getNewMonths() { return newMonths; }

    public void setNewMonths(BigDecimal newMonths) { this.newMonths = newMonths; }

    public BigDecimal getRaisePct() { return raisePct; }

    public void setRaisePct(BigDecimal raisePct) { this.raisePct = raisePct; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }

    public int getOperatorEmpNo() { return operatorEmpNo; }

    public void setOperatorEmpNo(int operatorEmpNo) { this.operatorEmpNo = operatorEmpNo; }

    public LocalDate getEffectiveDate() { return effectiveDate; }

    public void setEffectiveDate(LocalDate effectiveDate) { this.effectiveDate = effectiveDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
