package com.hr.model.dto.view;

import java.time.LocalDate;

/** 司龄徽章视图。 */
public class Badge {
    private String key;
    private String name;
    private int years;
    private boolean lit;
    private LocalDate date;
    private long daysLeft;

    public Badge() {
    }

    public Badge(String key, String name, int years, boolean lit, LocalDate date, long daysLeft) {
        this.key = key;
        this.name = name;
        this.years = years;
        this.lit = lit;
        this.date = date;
        this.daysLeft = daysLeft;
    }

    public String getKey() { return key; }

    public void setKey(String key) { this.key = key; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public int getYears() { return years; }

    public void setYears(int years) { this.years = years; }

    public boolean isLit() { return lit; }

    public void setLit(boolean lit) { this.lit = lit; }

    public LocalDate getDate() { return date; }

    public void setDate(LocalDate date) { this.date = date; }

    public long getDaysLeft() { return daysLeft; }

    public void setDaysLeft(long daysLeft) { this.daysLeft = daysLeft; }
}
