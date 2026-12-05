package com.hr.model.entity;

import com.hr.model.enums.Role;
import java.time.LocalDateTime;

/** 用户账号实体，对应表 user_account。 */
public class UserAccount {
    private int id;
    private int empNo;
    private String username;
    private String passwordHash;
    private Role role;
    private boolean enabled;
    private boolean mustChangePwd;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;

    public UserAccount() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getUsername() { return username; }

    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Role getRole() { return role; }

    public void setRole(Role role) { this.role = role; }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isMustChangePwd() { return mustChangePwd; }

    public void setMustChangePwd(boolean mustChangePwd) { this.mustChangePwd = mustChangePwd; }

    public LocalDateTime getLastLoginAt() { return lastLoginAt; }

    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
