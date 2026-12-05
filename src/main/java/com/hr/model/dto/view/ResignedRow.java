package com.hr.model.dto.view;

import com.hr.model.enums.Rehire;
import com.hr.model.enums.ResignType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 离职员工列表行视图。 */
public class ResignedRow {
    private int id;
    private int empNo;
    private String name;
    private String deptName;
    private String position;
    private LocalDate hireDate;
    private LocalDate lastDay;
    private ResignType type;
    private Rehire rehire;
    private BigDecimal compensation;
    private String handledByName;
    private LocalDateTime createdAt;
    private String certNo;

    public ResignedRow() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getPosition() { return position; }

    public void setPosition(String position) { this.position = position; }

    public LocalDate getHireDate() { return hireDate; }

    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }

    public LocalDate getLastDay() { return lastDay; }

    public void setLastDay(LocalDate lastDay) { this.lastDay = lastDay; }

    public ResignType getType() { return type; }

    public void setType(ResignType type) { this.type = type; }

    public Rehire getRehire() { return rehire; }

    public void setRehire(Rehire rehire) { this.rehire = rehire; }

    public BigDecimal getCompensation() { return compensation; }

    public void setCompensation(BigDecimal compensation) { this.compensation = compensation; }

    public String getHandledByName() { return handledByName; }

    public void setHandledByName(String handledByName) { this.handledByName = handledByName; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCertNo() { return certNo; }

    public void setCertNo(String certNo) { this.certNo = certNo; }
}
