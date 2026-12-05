package com.hr.model.dto;

import java.math.BigDecimal;

/** 现金奖励命令。 */
public class CashRewardCmd {
    private int empNo;
    private BigDecimal amount;
    private String reason;

    public CashRewardCmd() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public BigDecimal getAmount() { return amount; }

    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }
}
