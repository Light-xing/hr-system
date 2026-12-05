package com.hr.model.dto;

import java.util.ArrayList;
import java.util.List;

/** 批量评级命令。 */
public class RateCmd {
    private int cycleId;
    private Integer scopeDeptId;
    private List<RatingItem> items = new ArrayList<>();
    private String note;

    public RateCmd() {
    }

    public int getCycleId() { return cycleId; }

    public void setCycleId(int cycleId) { this.cycleId = cycleId; }

    public Integer getScopeDeptId() { return scopeDeptId; }

    public void setScopeDeptId(Integer scopeDeptId) { this.scopeDeptId = scopeDeptId; }

    public List<RatingItem> getItems() { return items; }

    public void setItems(List<RatingItem> items) { this.items = items; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }
}
