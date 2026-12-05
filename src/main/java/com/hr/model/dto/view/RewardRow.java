package com.hr.model.dto.view;

import com.hr.model.enums.RewardStatus;
import com.hr.model.enums.RewardType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 奖励列表行视图。 */
public class RewardRow {
    private int id;
    private int empNo;
    private String name;
    private String deptName;
    private RewardType type;
    private BigDecimal amount;
    private BigDecimal suggestedAmount;
    private RewardStatus status;
    private String sourceCycleName;
    private String reason;
    private String createdByName;
    private String grantedByName;
    private LocalDateTime grantedAt;
    private LocalDateTime createdAt;
    private Integer shares;
    private BigDecimal pricePerShare;
    private LocalDate grantDate;

    public RewardRow() {
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDeptName() { return deptName; }

    public void setDeptName(String deptName) { this.deptName = deptName; }

    public RewardType getType() { return type; }

    public void setType(RewardType type) { this.type = type; }

    public BigDecimal getAmount() { return amount; }

    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getSuggestedAmount() { return suggestedAmount; }

    public void setSuggestedAmount(BigDecimal suggestedAmount) { this.suggestedAmount = suggestedAmount; }

    public RewardStatus getStatus() { return status; }

    public void setStatus(RewardStatus status) { this.status = status; }

    public String getSourceCycleName() { return sourceCycleName; }

    public void setSourceCycleName(String sourceCycleName) { this.sourceCycleName = sourceCycleName; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }

    public String getCreatedByName() { return createdByName; }

    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public String getGrantedByName() { return grantedByName; }

    public void setGrantedByName(String grantedByName) { this.grantedByName = grantedByName; }

    public LocalDateTime getGrantedAt() { return grantedAt; }

    public void setGrantedAt(LocalDateTime grantedAt) { this.grantedAt = grantedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getShares() { return shares; }

    public void setShares(Integer shares) { this.shares = shares; }

    public BigDecimal getPricePerShare() { return pricePerShare; }

    public void setPricePerShare(BigDecimal pricePerShare) { this.pricePerShare = pricePerShare; }

    public LocalDate getGrantDate() { return grantDate; }

    public void setGrantDate(LocalDate grantDate) { this.grantDate = grantDate; }
}
