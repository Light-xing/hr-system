package com.hr.model.dto.view;

import java.time.LocalDate;

/** 绩效评级历史行视图。 */
public class RatingHistoryRow {
    private int cycleId;
    private String cycleName;
    private LocalDate cycleEnd;
    private String grade;
    private String gradeLabel;
    private int score;
    private String calibNote;

    public RatingHistoryRow() {
    }

    public int getCycleId() { return cycleId; }

    public void setCycleId(int cycleId) { this.cycleId = cycleId; }

    public String getCycleName() { return cycleName; }

    public void setCycleName(String cycleName) { this.cycleName = cycleName; }

    public LocalDate getCycleEnd() { return cycleEnd; }

    public void setCycleEnd(LocalDate cycleEnd) { this.cycleEnd = cycleEnd; }

    public String getGrade() { return grade; }

    public void setGrade(String grade) { this.grade = grade; }

    public String getGradeLabel() { return gradeLabel; }

    public void setGradeLabel(String gradeLabel) { this.gradeLabel = gradeLabel; }

    public int getScore() { return score; }

    public void setScore(int score) { this.score = score; }

    public String getCalibNote() { return calibNote; }

    public void setCalibNote(String calibNote) { this.calibNote = calibNote; }
}
