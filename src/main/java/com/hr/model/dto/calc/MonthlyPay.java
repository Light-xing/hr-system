package com.hr.model.dto.calc;

import java.math.BigDecimal;
import java.time.YearMonth;

/** PayHistory 的月度输出：某个自然月月末生效的薪资状态。 */
public class MonthlyPay {
    private YearMonth yearMonth;
    private BigDecimal base;
    private BigDecimal allowance;
    private BigDecimal monthsPerYear;
    private String levelCode;

    public MonthlyPay() {
    }

    public MonthlyPay(YearMonth yearMonth, BigDecimal base, BigDecimal allowance, BigDecimal monthsPerYear,
                      String levelCode) {
        this.yearMonth = yearMonth;
        this.base = base;
        this.allowance = allowance;
        this.monthsPerYear = monthsPerYear;
        this.levelCode = levelCode;
    }

    /** 月薪 + 补贴。 */
    public BigDecimal getTotal() {
        return base.add(allowance);
    }

    public YearMonth getYearMonth() {
        return yearMonth;
    }

    public void setYearMonth(YearMonth yearMonth) {
        this.yearMonth = yearMonth;
    }

    public BigDecimal getBase() {
        return base;
    }

    public void setBase(BigDecimal base) {
        this.base = base;
    }

    public BigDecimal getAllowance() {
        return allowance;
    }

    public void setAllowance(BigDecimal allowance) {
        this.allowance = allowance;
    }

    public BigDecimal getMonthsPerYear() {
        return monthsPerYear;
    }

    public void setMonthsPerYear(BigDecimal monthsPerYear) {
        this.monthsPerYear = monthsPerYear;
    }

    public String getLevelCode() {
        return levelCode;
    }

    public void setLevelCode(String levelCode) {
        this.levelCode = levelCode;
    }
}
