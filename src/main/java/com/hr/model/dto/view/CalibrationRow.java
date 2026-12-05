package com.hr.model.dto.view;

import com.hr.model.enums.Bucket;

/** 绩效校准行视图。 */
public class CalibrationRow {
    private int empNo;
    private String name;
    private String deptName;
    private String levelCode;
    private int confirmedCount;
    private String achievementSummary;
    private String grade;
    private String gradeLabel;
    private Bucket bucket;
    private boolean rateable;
    private String blockReason;
    private String calibNote;

    public CalibrationRow() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getLevelCode() { return levelCode; }

    public void setLevelCode(String levelCode) { this.levelCode = levelCode; }

    public int getConfirmedCount() { return confirmedCount; }

    public void setConfirmedCount(int confirmedCount) { this.confirmedCount = confirmedCount; }

    public String getAchievementSummary() { return achievementSummary; }

    public void setAchievementSummary(String achievementSummary) { this.achievementSummary = achievementSummary; }

    public String getGrade() { return grade; }

    public void setGrade(String grade) { this.grade = grade; }

    public String getGradeLabel() { return gradeLabel; }

    public void setGradeLabel(String gradeLabel) { this.gradeLabel = gradeLabel; }

    public Bucket getBucket() { return bucket; }

    public void setBucket(Bucket bucket) { this.bucket = bucket; }

    public boolean isRateable() { return rateable; }

    public void setRateable(boolean rateable) { this.rateable = rateable; }

    public String getBlockReason() { return blockReason; }

    public void setBlockReason(String blockReason) { this.blockReason = blockReason; }

    public String getCalibNote() { return calibNote; }

    public void setCalibNote(String calibNote) { this.calibNote = calibNote; }
}
