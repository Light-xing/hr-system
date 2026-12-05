package com.hr.model.entity;

import com.hr.model.enums.Track;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** 职级实体，对应表 job_level。 */
public class JobLevel {
    private String code;
    private Track track;
    private int rankOrder;
    private String title;
    private BigDecimal salaryMin;
    private BigDecimal salaryMid;
    private BigDecimal salaryMax;

    public JobLevel() {
    }

    public String getCode() { return code; }

    public void setCode(String code) { this.code = code; }

    public Track getTrack() { return track; }

    public void setTrack(Track track) { this.track = track; }

    public int getRankOrder() { return rankOrder; }

    public void setRankOrder(int rankOrder) { this.rankOrder = rankOrder; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public BigDecimal getSalaryMin() { return salaryMin; }

    public void setSalaryMin(BigDecimal salaryMin) { this.salaryMin = salaryMin; }

    public BigDecimal getSalaryMid() { return salaryMid; }

    public void setSalaryMid(BigDecimal salaryMid) { this.salaryMid = salaryMid; }

    public BigDecimal getSalaryMax() { return salaryMax; }

    public void setSalaryMax(BigDecimal salaryMax) { this.salaryMax = salaryMax; }

    public boolean contains(BigDecimal base) {
        if (base == null || salaryMin == null || salaryMax == null) {
            return false;
        }
        return salaryMin.compareTo(base) <= 0 && base.compareTo(salaryMax) <= 0;
    }

    public BigDecimal cr(BigDecimal base) {
        return base.divide(salaryMid, 2, RoundingMode.HALF_UP);
    }
}
