package com.hr.model.dto.view;

import java.math.BigDecimal;

/** 薪酬构成汇总行视图。 */
public class CompositionRow {
    private String name;
    private BigDecimal base;
    private BigDecimal allowance;
    private BigDecimal bonus;
    private BigDecimal cash;
    private BigDecimal stock;

    public CompositionRow() {
    }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public BigDecimal getBase() { return base; }

    public void setBase(BigDecimal base) { this.base = base; }

    public BigDecimal getAllowance() { return allowance; }

    public void setAllowance(BigDecimal allowance) { this.allowance = allowance; }

    public BigDecimal getBonus() { return bonus; }

    public void setBonus(BigDecimal bonus) { this.bonus = bonus; }

    public BigDecimal getCash() { return cash; }

    public void setCash(BigDecimal cash) { this.cash = cash; }

    public BigDecimal getStock() { return stock; }

    public void setStock(BigDecimal stock) { this.stock = stock; }
}
