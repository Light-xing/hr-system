package com.hr.model.dto.view;

import java.math.BigDecimal;

/** 年度收入合计视图。 */
public class YearTotal {
    private int year;
    private BigDecimal total;
    private boolean estimated;

    public YearTotal() {
    }

    public YearTotal(int year, BigDecimal total, boolean estimated) {
        this.year = year;
        this.total = total;
        this.estimated = estimated;
    }

    public int getYear() { return year; }

    public void setYear(int year) { this.year = year; }

    public BigDecimal getTotal() { return total; }

    public void setTotal(BigDecimal total) { this.total = total; }

    public boolean isEstimated() { return estimated; }

    public void setEstimated(boolean estimated) { this.estimated = estimated; }
}
