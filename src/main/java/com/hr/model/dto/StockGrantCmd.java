package com.hr.model.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 股票授予命令。 */
public class StockGrantCmd {
    private int empNo;
    private int shares;
    private BigDecimal pricePerShare;
    private LocalDate grantDate;
    private String reason;

    public StockGrantCmd() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public int getShares() { return shares; }

    public void setShares(int shares) { this.shares = shares; }

    public BigDecimal getPricePerShare() { return pricePerShare; }

    public void setPricePerShare(BigDecimal pricePerShare) { this.pricePerShare = pricePerShare; }

    public LocalDate getGrantDate() { return grantDate; }

    public void setGrantDate(LocalDate grantDate) { this.grantDate = grantDate; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }
}
