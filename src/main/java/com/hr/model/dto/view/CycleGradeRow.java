package com.hr.model.dto.view;

import com.hr.model.enums.Bucket;

/** 周期等级统计行视图。 */
public class CycleGradeRow {
    private int cycleId;
    private String cycleName;
    private String grade;
    private String gradeLabel;
    private Bucket bucket;
    private int score;
    private int confirmedCount;

    public CycleGradeRow() {
    }

    public int getCycleId() { return cycleId; }

    public void setCycleId(int cycleId) { this.cycleId = cycleId; }

    public String getCycleName() { return cycleName; }

    public void setCycleName(String cycleName) { this.cycleName = cycleName; }

    public String getGrade() { return grade; }

    public void setGrade(String grade) { this.grade = grade; }

    public String getGradeLabel() { return gradeLabel; }

    public void setGradeLabel(String gradeLabel) { this.gradeLabel = gradeLabel; }

    public Bucket getBucket() { return bucket; }

    public void setBucket(Bucket bucket) { this.bucket = bucket; }

    public int getScore() { return score; }

    public void setScore(int score) { this.score = score; }

    public int getConfirmedCount() { return confirmedCount; }

    public void setConfirmedCount(int confirmedCount) { this.confirmedCount = confirmedCount; }
}
