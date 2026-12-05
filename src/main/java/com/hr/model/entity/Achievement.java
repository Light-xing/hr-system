package com.hr.model.entity;

import com.hr.model.enums.AchievementStatus;
import java.time.LocalDateTime;

/** 绩效成果实体，对应表 achievement。 */
public class Achievement {
    private int id;
    private int empNo;
    private int cycleId;
    private String title;
    private String detail;
    private AchievementStatus status;
    private Integer reviewedBy;
    private LocalDateTime reviewedAt;
    private String reviewComment;
    private LocalDateTime createdAt;

    public Achievement() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public int getCycleId() { return cycleId; }

    public void setCycleId(int cycleId) { this.cycleId = cycleId; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getDetail() { return detail; }

    public void setDetail(String detail) { this.detail = detail; }

    public AchievementStatus getStatus() { return status; }

    public void setStatus(AchievementStatus status) { this.status = status; }

    public Integer getReviewedBy() { return reviewedBy; }

    public void setReviewedBy(Integer reviewedBy) { this.reviewedBy = reviewedBy; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }

    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getReviewComment() { return reviewComment; }

    public void setReviewComment(String reviewComment) { this.reviewComment = reviewComment; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
