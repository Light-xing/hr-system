package com.hr.model.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 工作经历实体，对应表 work_history。 */
public class WorkHistory {
    private int id;
    private int empNo;
    private String company;
    private String position;
    private LocalDate startDate;
    private LocalDate endDate;
    private String description;
    private LocalDateTime createdAt;

    public WorkHistory() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getCompany() { return company; }

    public void setCompany(String company) { this.company = company; }

    public String getPosition() { return position; }

    public void setPosition(String position) { this.position = position; }

    public LocalDate getStartDate() { return startDate; }

    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }

    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
