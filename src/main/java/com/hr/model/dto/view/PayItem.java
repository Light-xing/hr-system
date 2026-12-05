package com.hr.model.dto.view;

import java.math.BigDecimal;

/** 薪酬构成项视图。 */
public class PayItem {
    private String key;
    private String name;
    private BigDecimal amount;

    public PayItem() {
    }

    public PayItem(String key, String name, BigDecimal amount) {
        this.key = key;
        this.name = name;
        this.amount = amount;
    }

    public String getKey() { return key; }

    public void setKey(String key) { this.key = key; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public BigDecimal getAmount() { return amount; }

    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
