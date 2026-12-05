package com.hr.model.dto;

import com.hr.model.enums.Rehire;
import com.hr.model.enums.ResignType;
import java.time.LocalDate;

/** 离职办理命令。 */
public class OffboardCmd {
    private int empNo;
    private ResignType type;
    private LocalDate lastDay;
    private Rehire rehire;
    private String reason;
    private boolean confirmed;

    public OffboardCmd() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public ResignType getType() { return type; }

    public void setType(ResignType type) { this.type = type; }

    public LocalDate getLastDay() { return lastDay; }

    public void setLastDay(LocalDate lastDay) { this.lastDay = lastDay; }

    public Rehire getRehire() { return rehire; }

    public void setRehire(Rehire rehire) { this.rehire = rehire; }

    public String getReason() { return reason; }

    public void setReason(String reason) { this.reason = reason; }

    public boolean isConfirmed() { return confirmed; }

    public void setConfirmed(boolean confirmed) { this.confirmed = confirmed; }
}
