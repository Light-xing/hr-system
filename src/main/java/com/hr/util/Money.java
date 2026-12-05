package com.hr.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 金额与比例的统一口径：金额保留 2 位小数、比例保留 4 位，舍入方式 HALF_UP。禁止用 double 算钱。 */
public final class Money {
    public static final BigDecimal ZERO = new BigDecimal("0.00");
    public static final BigDecimal TWELVE = new BigDecimal("12");
    public static final BigDecimal HUNDRED = new BigDecimal("100");

    private Money() {
    }

    /** 保留 2 位小数；null 视为 0。 */
    public static BigDecimal of(BigDecimal v) {
        return v == null ? ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(String v) {
        return of(new BigDecimal(v));
    }

    public static BigDecimal of(long v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    /** a × b，结果保留 2 位小数。 */
    public static BigDecimal mul(BigDecimal a, BigDecimal b) {
        return of(nz(a).multiply(nz(b)));
    }

    /** num ÷ den，保留 4 位小数；分母为 0 时返回 0。 */
    public static BigDecimal ratio(BigDecimal num, BigDecimal den) {
        if (den == null || den.signum() == 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return nz(num).divide(den, 4, RoundingMode.HALF_UP);
    }

    /** 涨幅 = (新 − 旧) ÷ 旧，保留 4 位小数。 */
    public static BigDecimal raisePct(BigDecimal oldV, BigDecimal newV) {
        return ratio(nz(newV).subtract(nz(oldV)), oldV);
    }

    /** num ÷ den，保留 2 位小数（金额平均值等）；分母为 0 时返回 0。 */
    public static BigDecimal div(BigDecimal num, BigDecimal den) {
        if (den == null || den.signum() == 0) {
            return ZERO;
        }
        return nz(num).divide(den, 2, RoundingMode.HALF_UP);
    }
}
