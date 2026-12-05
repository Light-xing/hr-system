package com.hr.model.dto.view;

import java.util.ArrayList;
import java.util.List;

/** 数据分析页面数据视图。 */
public class AnalyticsData {
    private List<EmpBrief> employees = new ArrayList<>();
    private List<NameValue> salaryShare = new ArrayList<>();
    private List<CompositionRow> composition = new ArrayList<>();
    private List<Series> salaryCurves = new ArrayList<>();
    private List<String> cycles = new ArrayList<>();
    private List<Series> perfCurves = new ArrayList<>();
    private List<Series> achievementCounts = new ArrayList<>();

    public AnalyticsData() {
    }

    public List<EmpBrief> getEmployees() { return employees; }

    public void setEmployees(List<EmpBrief> employees) { this.employees = employees; }

    public List<NameValue> getSalaryShare() { return salaryShare; }

    public void setSalaryShare(List<NameValue> salaryShare) { this.salaryShare = salaryShare; }

    public List<CompositionRow> getComposition() { return composition; }

    public void setComposition(List<CompositionRow> composition) { this.composition = composition; }

    public List<Series> getSalaryCurves() { return salaryCurves; }

    public void setSalaryCurves(List<Series> salaryCurves) { this.salaryCurves = salaryCurves; }

    public List<String> getCycles() { return cycles; }

    public void setCycles(List<String> cycles) { this.cycles = cycles; }

    public List<Series> getPerfCurves() { return perfCurves; }

    public void setPerfCurves(List<Series> perfCurves) { this.perfCurves = perfCurves; }

    public List<Series> getAchievementCounts() { return achievementCounts; }

    public void setAchievementCounts(List<Series> achievementCounts) { this.achievementCounts = achievementCounts; }
}
