package com.hr.model.entity;

import java.time.LocalDateTime;

/** 绩效评级实体，对应表 perf_rating。 */
public class PerfRating {
    private int id;
    private int cycleId;
    private int empNo;
    private String grade;
    private String calibNote;
    private int ratedBy;
    private LocalDateTime ratedAt;

    public PerfRating() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getCycleId() { return cycleId; }

    public void setCycleId(int cycleId) { this.cycleId = cycleId; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getGrade() { return grade; }

    public void setGrade(String grade) { this.grade = grade; }

    public String getCalibNote() { return calibNote; }

    public void setCalibNote(String calibNote) { this.calibNote = calibNote; }

    public int getRatedBy() { return ratedBy; }

    public void setRatedBy(int ratedBy) { this.ratedBy = ratedBy; }

    public LocalDateTime getRatedAt() { return ratedAt; }

    public void setRatedAt(LocalDateTime ratedAt) { this.ratedAt = ratedAt; }
}
