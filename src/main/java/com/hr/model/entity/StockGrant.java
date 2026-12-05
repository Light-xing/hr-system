package com.hr.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 股票授予实体，对应表 stock_grant。 */
public class StockGrant {
    private int id;
    private int rewardId;
    private LocalDate grantDate;
    private int shares;
    private BigDecimal pricePerShare;
    private int vestYears;

    public StockGrant() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getRewardId() { return rewardId; }

    public void setRewardId(int rewardId) { this.rewardId = rewardId; }

    public LocalDate getGrantDate() { return grantDate; }

    public void setGrantDate(LocalDate grantDate) { this.grantDate = grantDate; }

    public int getShares() { return shares; }

    public void setShares(int shares) { this.shares = shares; }

    public BigDecimal getPricePerShare() { return pricePerShare; }

    public void setPricePerShare(BigDecimal pricePerShare) { this.pricePerShare = pricePerShare; }

    public int getVestYears() { return vestYears; }

    public void setVestYears(int vestYears) { this.vestYears = vestYears; }
}
