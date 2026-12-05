package com.hr.model.dto.view;

import com.hr.model.entity.Employee;
import com.hr.model.entity.JobLevel;
import com.hr.model.entity.MeritCell;
import com.hr.model.entity.PerfCycle;
import com.hr.model.entity.PerfRating;
import com.hr.model.entity.Salary;
import com.hr.model.entity.SalaryBudget;
import com.hr.model.entity.SalaryChange;
import com.hr.model.enums.Bucket;
import com.hr.model.enums.CrZone;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 调薪工作台视图。 */
public class DeskView {
    private Employee employee;
    private String deptName;
    private String tenureText;
    private Salary salary;
    private JobLevel level;
    private List<JobLevel> levels = new ArrayList<>();
    private PerfCycle reviewCycle;
    private PerfRating rating;
    private String gradeLabel;
    private Bucket bucket;
    private BigDecimal cr;
    private CrZone crZone;
    private MeritCell suggestion;
    private SalaryBudget budget;
    private List<SalaryChange> history = new ArrayList<>();
    private List<CycleGradeRow> recentRatings = new ArrayList<>();
    private PackageView packageSummary;
    private boolean canSubmit;
    private String blockReason;
    private String pageJson;

    public DeskView() {
    }

    public Employee getEmployee() { return employee; }

    public void setEmployee(Employee employee) { this.employee = employee; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getTenureText() { return tenureText; }

    public void setTenureText(String tenureText) { this.tenureText = tenureText; }

    public Salary getSalary() { return salary; }

    public void setSalary(Salary salary) { this.salary = salary; }

    public JobLevel getLevel() { return level; }

    public void setLevel(JobLevel level) { this.level = level; }

    public List<JobLevel> getLevels() { return levels; }

    public void setLevels(List<JobLevel> levels) { this.levels = levels; }

    public PerfCycle getReviewCycle() { return reviewCycle; }

    public void setReviewCycle(PerfCycle reviewCycle) { this.reviewCycle = reviewCycle; }

    public PerfRating getRating() { return rating; }

    public void setRating(PerfRating rating) { this.rating = rating; }

    public String getGradeLabel() { return gradeLabel; }

    public void setGradeLabel(String gradeLabel) { this.gradeLabel = gradeLabel; }

    public Bucket getBucket() { return bucket; }

    public void setBucket(Bucket bucket) { this.bucket = bucket; }

    public BigDecimal getCr() { return cr; }

    public void setCr(BigDecimal cr) { this.cr = cr; }

    public CrZone getCrZone() { return crZone; }

    public void setCrZone(CrZone crZone) { this.crZone = crZone; }

    public MeritCell getSuggestion() { return suggestion; }

    public void setSuggestion(MeritCell suggestion) { this.suggestion = suggestion; }

    public SalaryBudget getBudget() { return budget; }

    public void setBudget(SalaryBudget budget) { this.budget = budget; }

    public List<SalaryChange> getHistory() { return history; }

    public void setHistory(List<SalaryChange> history) { this.history = history; }

    public List<CycleGradeRow> getRecentRatings() { return recentRatings; }

    public void setRecentRatings(List<CycleGradeRow> recentRatings) { this.recentRatings = recentRatings; }

    public PackageView getPackageSummary() { return packageSummary; }

    public void setPackageSummary(PackageView packageSummary) { this.packageSummary = packageSummary; }

    public boolean isCanSubmit() { return canSubmit; }

    public void setCanSubmit(boolean canSubmit) { this.canSubmit = canSubmit; }

    public String getBlockReason() { return blockReason; }

    public void setBlockReason(String blockReason) { this.blockReason = blockReason; }

    public String getPageJson() { return pageJson; }

    public void setPageJson(String pageJson) { this.pageJson = pageJson; }
}
