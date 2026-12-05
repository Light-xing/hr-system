package com.hr.model.dto.calc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 补偿计算结果，同时用于预览 JSON、离职快照和离职库展示。 */
public class SeveranceResult {
    private String type;
    private String typeLabel;
    private String basis;
    /** 封顶前的工龄 N。 */
    private BigDecimal rawN;
    /** 封顶后的工龄 N。 */
    private BigDecimal serviceN;
    private int windowMonths;
    private BigDecimal avgMonthly;
    /** 封顶线 = 3 × 社平月工资。 */
    private BigDecimal capLine;
    private boolean capped;
    private BigDecimal baseUsed;
    private int multiplier;
    /** 经济补偿（或赔偿金）= N × 基数 × 倍数。 */
    private BigDecimal severancePay;
    private BigDecimal noticePay;
    /** 合计 = 经济补偿 + 代通知金。 */
    private BigDecimal compensation;
    private List<String> steps = new ArrayList<>();

    public SeveranceResult() {
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public void setTypeLabel(String typeLabel) {
        this.typeLabel = typeLabel;
    }

    public String getBasis() {
        return basis;
    }

    public void setBasis(String basis) {
        this.basis = basis;
    }

    public BigDecimal getRawN() {
        return rawN;
    }

    public void setRawN(BigDecimal rawN) {
        this.rawN = rawN;
    }

    public BigDecimal getServiceN() {
        return serviceN;
    }

    public void setServiceN(BigDecimal serviceN) {
        this.serviceN = serviceN;
    }

    public int getWindowMonths() {
        return windowMonths;
    }

    public void setWindowMonths(int windowMonths) {
        this.windowMonths = windowMonths;
    }

    public BigDecimal getAvgMonthly() {
        return avgMonthly;
    }

    public void setAvgMonthly(BigDecimal avgMonthly) {
        this.avgMonthly = avgMonthly;
    }

    public BigDecimal getCapLine() {
        return capLine;
    }

    public void setCapLine(BigDecimal capLine) {
        this.capLine = capLine;
    }

    public boolean isCapped() {
        return capped;
    }

    public void setCapped(boolean capped) {
        this.capped = capped;
    }

    public BigDecimal getBaseUsed() {
        return baseUsed;
    }

    public void setBaseUsed(BigDecimal baseUsed) {
        this.baseUsed = baseUsed;
    }

    public int getMultiplier() {
        return multiplier;
    }

    public void setMultiplier(int multiplier) {
        this.multiplier = multiplier;
    }

    public BigDecimal getSeverancePay() {
        return severancePay;
    }

    public void setSeverancePay(BigDecimal severancePay) {
        this.severancePay = severancePay;
    }

    public BigDecimal getNoticePay() {
        return noticePay;
    }

    public void setNoticePay(BigDecimal noticePay) {
        this.noticePay = noticePay;
    }

    public BigDecimal getCompensation() {
        return compensation;
    }

    public void setCompensation(BigDecimal compensation) {
        this.compensation = compensation;
    }

    public List<String> getSteps() {
        return steps;
    }

    public void setSteps(List<String> steps) {
        this.steps = steps;
    }
}
