package com.hr.model.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/** 部门薪酬预算实体，对应表 salary_budget。 */
public class SalaryBudget {
    private int id;
    private int deptId;
    private int cycleId;
    private BigDecimal totalAmount;
    private BigDecimal usedAmount;
    private LocalDateTime createdAt;

    public SalaryBudget() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getDeptId() { return deptId; }

    public void setDeptId(int deptId) { this.deptId = deptId; }

    public int getCycleId() { return cycleId; }

    public void setCycleId(int cycleId) { this.cycleId = cycleId; }

    public BigDecimal getTotalAmount() { return totalAmount; }

    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public BigDecimal getUsedAmount() { return usedAmount; }

    public void setUsedAmount(BigDecimal usedAmount) { this.usedAmount = usedAmount; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public BigDecimal getRemaining() {
        return totalAmount.subtract(usedAmount);
    }

    public BigDecimal getUsedRatio() {
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return usedAmount.divide(totalAmount, 4, RoundingMode.HALF_UP);
    }
}
