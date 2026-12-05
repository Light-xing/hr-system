package com.hr.model.entity;

import java.time.LocalDateTime;

/** 部门实体，对应表 department。 */
public class Department {
    private int id;
    private String name;
    private LocalDateTime createdAt;

    public Department() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
