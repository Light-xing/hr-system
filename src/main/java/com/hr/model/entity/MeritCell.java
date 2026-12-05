package com.hr.model.entity;

import com.hr.model.enums.Bucket;
import com.hr.model.enums.CrZone;
import java.math.BigDecimal;

/** 绩效调薪矩阵单元实体，对应表 merit_cell。 */
public class MeritCell {
    private Bucket bucket;
    private CrZone crZone;
    private BigDecimal minPct;
    private BigDecimal maxPct;

    public MeritCell() {
    }

    public Bucket getBucket() { return bucket; }

    public void setBucket(Bucket bucket) { this.bucket = bucket; }

    public CrZone getCrZone() { return crZone; }

    public void setCrZone(CrZone crZone) { this.crZone = crZone; }

    public BigDecimal getMinPct() { return minPct; }

    public void setMinPct(BigDecimal minPct) { this.minPct = minPct; }

    public BigDecimal getMaxPct() { return maxPct; }

    public void setMaxPct(BigDecimal maxPct) { this.maxPct = maxPct; }

    public boolean contains(BigDecimal pct) {
        if (pct == null || minPct == null || maxPct == null) {
            return false;
        }
        return minPct.compareTo(pct) <= 0 && pct.compareTo(maxPct) <= 0;
    }
}
