package com.hr.model.dto.view;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 年度薪酬包视图。 */
public class PackageView {
    private int year;
    private BigDecimal baseMonthly;
    private BigDecimal allowance;
    private BigDecimal monthsPerYear;
    private String levelCode;
    private List<PayItem> composition = new ArrayList<>();
    private BigDecimal total;
    private BigDecimal stockPrice;
    private List<VestingEvent> vesting = new ArrayList<>();
    private List<YearTotal> yearly = new ArrayList<>();

    public PackageView() {
    }

    public int getYear() { return year; }

    public void setYear(int year) { this.year = year; }

    public BigDecimal getBaseMonthly() { return baseMonthly; }

    public void setBaseMonthly(BigDecimal baseMonthly) { this.baseMonthly = baseMonthly; }

    public BigDecimal getAllowance() { return allowance; }

    public void setAllowance(BigDecimal allowance) { this.allowance = allowance; }

    public BigDecimal getMonthsPerYear() { return monthsPerYear; }

    public void setMonthsPerYear(BigDecimal monthsPerYear) { this.monthsPerYear = monthsPerYear; }

    public String getLevelCode() { return levelCode; }

    public void setLevelCode(String levelCode) { this.levelCode = levelCode; }

    public List<PayItem> getComposition() { return composition; }

    public void setComposition(List<PayItem> composition) { this.composition = composition; }

    public BigDecimal getTotal() { return total; }

    public void setTotal(BigDecimal total) { this.total = total; }

    public BigDecimal getStockPrice() { return stockPrice; }

    public void setStockPrice(BigDecimal stockPrice) { this.stockPrice = stockPrice; }

    public List<VestingEvent> getVesting() { return vesting; }

    public void setVesting(List<VestingEvent> vesting) { this.vesting = vesting; }

    public List<YearTotal> getYearly() { return yearly; }

    public void setYearly(List<YearTotal> yearly) { this.yearly = yearly; }
}
