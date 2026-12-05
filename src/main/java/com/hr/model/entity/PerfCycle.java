package com.hr.model.entity;

import com.hr.model.enums.CycleStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 绩效周期实体，对应表 perf_cycle。 */
public class PerfCycle {
    private int id;
    private String name;
    private LocalDate startDate;
    private LocalDate endDate;
    private CycleStatus status;
    private LocalDateTime closedAt;

    public PerfCycle() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public LocalDate getStartDate() { return startDate; }

    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }

    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public CycleStatus getStatus() { return status; }

    public void setStatus(CycleStatus status) { this.status = status; }

    public LocalDateTime getClosedAt() { return closedAt; }

    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
