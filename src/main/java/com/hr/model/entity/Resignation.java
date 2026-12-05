package com.hr.model.entity;

import com.hr.model.enums.Rehire;
import com.hr.model.enums.ResignType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 离职记录实体，对应表 resignation。 */
public class Resignation {
    private int id;
    private int empNo;
    private ResignType type;
    private LocalDate lastDay;
    private String reason;
    private Rehire rehire;
    private BigDecimal serviceN;
    private BigDecimal avgMonthly;
    private BigDecimal baseUsed;
    private boolean capped;
    private int multiplier;
    private BigDecimal noticePay;
    private BigDecimal compensation;
    private int handledBy;
    private LocalDateTime createdAt;

    public Resignation() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public ResignType getType() { return type; }

    public void setType(ResignType type) { this.type = type; }

    public LocalDate getLastDay() { return lastDay; }

    public void setLastDay(LocalDate lastDay) { this.lastDay = lastDay; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }

    public Rehire getRehire() { return rehire; }

    public void setRehire(Rehire rehire) { this.rehire = rehire; }

    public BigDecimal getServiceN() { return serviceN; }

    public void setServiceN(BigDecimal serviceN) { this.serviceN = serviceN; }

    public BigDecimal getAvgMonthly() { return avgMonthly; }

    public void setAvgMonthly(BigDecimal avgMonthly) { this.avgMonthly = avgMonthly; }

    public BigDecimal getBaseUsed() { return baseUsed; }

    public void setBaseUsed(BigDecimal baseUsed) { this.baseUsed = baseUsed; }

    public boolean isCapped() { return capped; }

    public void setCapped(boolean capped) { this.capped = capped; }

    public int getMultiplier() { return multiplier; }

    public void setMultiplier(int multiplier) { this.multiplier = multiplier; }

    public BigDecimal getNoticePay() { return noticePay; }

    public void setNoticePay(BigDecimal noticePay) { this.noticePay = noticePay; }

    public BigDecimal getCompensation() { return compensation; }

    public void setCompensation(BigDecimal compensation) { this.compensation = compensation; }

    public int getHandledBy() { return handledBy; }

    public void setHandledBy(int handledBy) { this.handledBy = handledBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCertNo() {
        int year = createdAt == null ? LocalDate.now().getYear() : createdAt.getYear();
        return String.format("LZ-%d-%04d", year, id);
    }
}
