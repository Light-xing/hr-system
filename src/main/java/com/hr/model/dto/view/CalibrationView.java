package com.hr.model.dto.view;

import com.hr.model.dto.calc.Distribution;
import com.hr.model.entity.Department;
import com.hr.model.entity.GradeConfig;
import com.hr.model.entity.PerfCycle;
import java.util.ArrayList;
import java.util.List;

/** 绩效校准页面视图。 */
public class CalibrationView {
    private List<PerfCycle> cycles = new ArrayList<>();
    private PerfCycle cycle;
    private List<Department> departments = new ArrayList<>();
    private Integer deptId;
    private List<GradeConfig> grades = new ArrayList<>();
    private List<CalibrationRow> rows = new ArrayList<>();
    private Distribution distribution;
    private int eligibleUnrated;
    /** 本周期仍待 HR 确认的在职员工业绩条数。 */
    private int pendingCount;
    /** 本周期待确认 + 已确认的业绩条数；为 0 时“开始校准”需要二次确认。 */
    private int achievementCount;
    private boolean editable;
    private String pageJson;

    public CalibrationView() {
    }

    public List<PerfCycle> getCycles() { return cycles; }

    public void setCycles(List<PerfCycle> cycles) { this.cycles = cycles; }

    public PerfCycle getCycle() { return cycle; }

    public void setCycle(PerfCycle cycle) { this.cycle = cycle; }

    public List<Department> getDepartments() { return departments; }

    public void setDepartments(List<Department> departments) { this.departments = departments; }

    public Integer getDeptId() { return deptId; }

    public void setDeptId(Integer deptId) { this.deptId = deptId; }

    public List<GradeConfig> getGrades() { return grades; }

    public void setGrades(List<GradeConfig> grades) { this.grades = grades; }

    public List<CalibrationRow> getRows() { return rows; }

    public void setRows(List<CalibrationRow> rows) { this.rows = rows; }

    public Distribution getDistribution() { return distribution; }

    public void setDistribution(Distribution distribution) { this.distribution = distribution; }

    public int getEligibleUnrated() { return eligibleUnrated; }

    public void setEligibleUnrated(int eligibleUnrated) { this.eligibleUnrated = eligibleUnrated; }

    public int getPendingCount() { return pendingCount; }

    public void setPendingCount(int pendingCount) { this.pendingCount = pendingCount; }

    public int getAchievementCount() { return achievementCount; }

    public void setAchievementCount(int achievementCount) { this.achievementCount = achievementCount; }

    public boolean isEditable() { return editable; }

    public void setEditable(boolean editable) { this.editable = editable; }

    public String getPageJson() { return pageJson; }

    public void setPageJson(String pageJson) { this.pageJson = pageJson; }
}
