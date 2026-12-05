package com.hr.model.entity;

import com.hr.model.enums.RewardStatus;
import com.hr.model.enums.RewardType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 特别奖励实体，对应表 special_reward。 */
public class SpecialReward {
    private int id;
    private int empNo;
    private RewardType type;
    private BigDecimal amount;
    private BigDecimal suggestedAmount;
    private RewardStatus status;
    private Integer sourceCycleId;
    private String reason;
    private int createdBy;
    private Integer grantedBy;
    private LocalDateTime grantedAt;
    private LocalDateTime createdAt;

    public SpecialReward() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public RewardType getType() { return type; }

    public void setType(RewardType type) { this.type = type; }

    public BigDecimal getAmount() { return amount; }

    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getSuggestedAmount() { return suggestedAmount; }

    public void setSuggestedAmount(BigDecimal suggestedAmount) { this.suggestedAmount = suggestedAmount; }

    public RewardStatus getStatus() { return status; }

    public void setStatus(RewardStatus status) { this.status = status; }

    public Integer getSourceCycleId() { return sourceCycleId; }

    public void setSourceCycleId(Integer sourceCycleId) { this.sourceCycleId = sourceCycleId; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }

    public int getCreatedBy() { return createdBy; }

    public void setCreatedBy(int createdBy) { this.createdBy = createdBy; }

    public Integer getGrantedBy() { return grantedBy; }

    public void setGrantedBy(Integer grantedBy) { this.grantedBy = grantedBy; }

    public LocalDateTime getGrantedAt() { return grantedAt; }

    public void setGrantedAt(LocalDateTime grantedAt) { this.grantedAt = grantedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
