package com.hr.model.enums;

/** 离职类型枚举，携带经济补偿计算参数。 */
public enum ResignType {
    RESIGN("员工主动辞职", 0, false, "《劳动合同法》第 37 条"),
    MUTUAL("协商一致解除", 1, false, "《劳动合同法》第 36、46 条"),
    CONTRACT_END("合同到期不续签", 1, false, "《劳动合同法》第 44、46 条"),
    LAYOFF_NOTICED("无过失性辞退（已提前通知）", 1, false, "《劳动合同法》第 40、46 条"),
    LAYOFF_NO_NOTICE("无过失性辞退（未提前通知）", 1, true, "《劳动合同法》第 40 条"),
    ILLEGAL("违法解除", 2, false, "《劳动合同法》第 48、87 条");

    private final String label;
    private final int multiplier;
    private final boolean noticePay;
    private final String basis;

    private ResignType(String label, int multiplier, boolean noticePay, String basis) {
        this.label = label;
        this.multiplier = multiplier;
        this.noticePay = noticePay;
        this.basis = basis;
    }

    public String getLabel() {
        return label;
    }

    public int getMultiplier() {
        return multiplier;
    }

    public boolean isNoticePay() {
        return noticePay;
    }

    public String getBasis() {
        return basis;
    }
}
