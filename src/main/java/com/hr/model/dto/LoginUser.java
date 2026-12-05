package com.hr.model.dto;

import com.hr.model.enums.Role;
import java.io.Serializable;

/** 存放在 session 中的登录身份。session 里只放它，所以必须可序列化。 */
public class LoginUser implements Serializable {
    private static final long serialVersionUID = 1L;

    private int accountId;
    private int empNo;
    private String username;
    private String name;
    private Role role;
    private int deptId;
    private String deptName;
    private boolean mustChangePwd;

    public LoginUser() {
    }

    public boolean isManager() {
        return role == Role.MANAGER;
    }

    public boolean isHr() {
        return role == Role.HR;
    }

    public boolean isEmployee() {
        return role == Role.EMPLOYEE;
    }

    public String getRoleLabel() {
        return role == null ? "" : role.getLabel();
    }

    public int getAccountId() {
        return accountId;
    }

    public void setAccountId(int accountId) {
        this.accountId = accountId;
    }

    public int getEmpNo() {
        return empNo;
    }

    public void setEmpNo(int empNo) {
        this.empNo = empNo;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public int getDeptId() {
        return deptId;
    }

    public void setDeptId(int deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public boolean isMustChangePwd() {
        return mustChangePwd;
    }

    public void setMustChangePwd(boolean mustChangePwd) {
        this.mustChangePwd = mustChangePwd;
    }
}
