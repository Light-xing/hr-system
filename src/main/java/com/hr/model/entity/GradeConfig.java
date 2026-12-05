package com.hr.model.entity;

import com.hr.model.enums.Bucket;
import java.math.BigDecimal;

/** 绩效等级配置实体，对应表 grade_config。 */
public class GradeConfig {
    private String grade;
    private Bucket bucket;
    private int score;
    private BigDecimal bonusCoef;
    private String label;
    private int sortOrder;

    public GradeConfig() {
    }

    public String getGrade() { return grade; }

    public void setGrade(String grade) { this.grade = grade; }

    public Bucket getBucket() { return bucket; }

    public void setBucket(Bucket bucket) { this.bucket = bucket; }

    public int getScore() { return score; }

    public void setScore(int score) { this.score = score; }

    public BigDecimal getBonusCoef() { return bonusCoef; }

    public void setBonusCoef(BigDecimal bonusCoef) { this.bonusCoef = bonusCoef; }

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    public int getSortOrder() { return sortOrder; }

    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
