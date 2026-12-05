package com.hr.model.dto.view;

import com.hr.model.entity.Employee;
import com.hr.model.entity.JobLevel;
import com.hr.model.entity.WorkHistory;
import java.util.ArrayList;
import java.util.List;

/** 员工档案视图。 */
public class ProfileView {
    private Employee employee;
    private String deptName;
    private JobLevel level;
    private List<WorkHistory> history = new ArrayList<>();

    public ProfileView() {
    }

    public Employee getEmployee() { return employee; }

    public void setEmployee(Employee employee) { this.employee = employee; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public JobLevel getLevel() { return level; }

    public void setLevel(JobLevel level) { this.level = level; }

    public List<WorkHistory> getHistory() { return history; }

    public void setHistory(List<WorkHistory> history) { this.history = history; }
}
