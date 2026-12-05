package com.hr.model.dto;

import com.hr.model.enums.Role;
import java.math.BigDecimal;
import java.time.LocalDate;

/** 新建员工账号命令。 */
public class CreateUserCmd {
    private String name;
    private int deptId;
    private String position;
    private String levelCode;
    private LocalDate hireDate;
    private Role role;
    private String username;
    private BigDecimal baseMonthly;
    private BigDecimal allowance;
    private BigDecimal monthsPerYear;

    public CreateUserCmd() {
    }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public int getDeptId() { return deptId; }

    public void setDeptId(int deptId) { this.deptId = deptId; }

    public String getPosition() { return position; }

    public void setPosition(String position) { this.position = position; }

    public String getLevelCode() { return levelCode; }

    public void setLevelCode(String levelCode) { this.levelCode = levelCode; }

    public LocalDate getHireDate() { return hireDate; }

    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }

    public Role getRole() { return role; }

    public void setRole(Role role) { this.role = role; }

    public String getUsername() { return username; }

    public void setUsername(String username) { this.username = username; }

    public BigDecimal getBaseMonthly() { return baseMonthly; }

    public void setBaseMonthly(BigDecimal baseMonthly) { this.baseMonthly = baseMonthly; }

    public BigDecimal getAllowance() { return allowance; }

    public void setAllowance(BigDecimal allowance) { this.allowance = allowance; }

    public BigDecimal getMonthsPerYear() { return monthsPerYear; }

    public void setMonthsPerYear(BigDecimal monthsPerYear) { this.monthsPerYear = monthsPerYear; }
}
