package com.hr.model.dto.view;

import java.math.BigDecimal;

/** 名称数值对视图。 */
public class NameValue {
    private String name;
    private BigDecimal value;

    public NameValue() {
    }

    public NameValue(String name, BigDecimal value) {
        this.name = name;
        this.value = value;
    }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public BigDecimal getValue() { return value; }

    public void setValue(BigDecimal value) { this.value = value; }
}
