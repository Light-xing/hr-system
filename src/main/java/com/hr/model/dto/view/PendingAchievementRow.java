package com.hr.model.dto.view;

import java.time.LocalDateTime;

/** 待确认绩效成果行视图。 */
public class PendingAchievementRow {
    private int id;
    private int empNo;
    private String name;
    private String deptName;
    private String cycleName;
    private String title;
    private String detail;
    private LocalDateTime createdAt;

    public PendingAchievementRow() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getCycleName() { return cycleName; }

    public void setCycleName(String cycleName) { this.cycleName = cycleName; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getDetail() { return detail; }

    public void setDetail(String detail) { this.detail = detail; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
