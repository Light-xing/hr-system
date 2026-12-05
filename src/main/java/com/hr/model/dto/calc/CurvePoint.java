package com.hr.model.dto.calc;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 薪资曲线上的一个点：生效日与当时的月薪。 */
public class CurvePoint {
    private LocalDate date;
    private BigDecimal value;

    public CurvePoint() {
    }

    public CurvePoint(LocalDate date, BigDecimal value) {
        this.date = date;
        this.value = value;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }
}
