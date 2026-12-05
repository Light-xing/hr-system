package com.hr.model.dto.view;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 股票归属事件视图。 */
public class VestingEvent {
    private int grantId;
    private LocalDate grantDate;
    private int seq;
    private LocalDate vestDate;
    private int shares;
    private String status;
    private BigDecimal value;

    public VestingEvent() {
    }

    public VestingEvent(int grantId, LocalDate grantDate, int seq, LocalDate vestDate,
                        int shares, String status, BigDecimal value) {
        this.grantId = grantId;
        this.grantDate = grantDate;
        this.seq = seq;
        this.vestDate = vestDate;
        this.shares = shares;
        this.status = status;
        this.value = value;
    }

    public int getGrantId() { return grantId; }

    public void setGrantId(int grantId) { this.grantId = grantId; }

    public LocalDate getGrantDate() { return grantDate; }

    public void setGrantDate(LocalDate grantDate) { this.grantDate = grantDate; }

    public int getSeq() { return seq; }

    public void setSeq(int seq) { this.seq = seq; }

    public LocalDate getVestDate() { return vestDate; }

    public void setVestDate(LocalDate vestDate) { this.vestDate = vestDate; }

    public int getShares() { return shares; }

    public void setShares(int shares) { this.shares = shares; }

    public String getStatus() { return status; }

    public void setStatus(String status) { this.status = status; }

    public BigDecimal getValue() { return value; }

    public void setValue(BigDecimal value) { this.value = value; }
}
