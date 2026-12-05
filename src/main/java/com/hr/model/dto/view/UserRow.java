package com.hr.model.dto.view;

import com.hr.model.enums.Role;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 用户账号列表行视图。 */
public class UserRow {
    private int empNo;
    private String name;
    private String deptName;
    private String position;
    private String levelCode;
    private LocalDate hireDate;
    private String username;
    private Role role;
    private boolean mustChangePwd;
    private LocalDateTime lastLoginAt;

    public UserRow() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getPosition() { return position; }

    public void setPosition(String position) { this.position = position; }

    public String getLevelCode() { return levelCode; }

    public void setLevelCode(String levelCode) { this.levelCode = levelCode; }

    public LocalDate getHireDate() { return hireDate; }

    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }

    public String getUsername() { return username; }

    public void setUsername(String username) { this.username = username; }

    public Role getRole() { return role; }

    public void setRole(Role role) { this.role = role; }

    public boolean isMustChangePwd() { return mustChangePwd; }

    public void setMustChangePwd(boolean mustChangePwd) { this.mustChangePwd = mustChangePwd; }

    public LocalDateTime getLastLoginAt() { return lastLoginAt; }

    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }
}
