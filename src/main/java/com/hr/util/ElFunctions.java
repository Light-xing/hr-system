package com.hr.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;

/**
 * JSP 用的 EL 函数（在 WEB-INF/hr.tld 中注册，前缀 f）。
 * fmt:formatDate 不支持 java.time，日期统一走这里。参数用 Object，EL 传 null 也安全。
 */
public final class ElFunctions {
    private ElFunctions() {
    }

    /** LocalDateTime → 2026-11-06 14:05；LocalDate → 2026-11-06。 */
    public static String dt(Object v) {
        if (v instanceof LocalDateTime t) {
            return DateFmt.dateTime(t);
        }
        if (v instanceof LocalDate d) {
            return DateFmt.iso(d);
        }
        return v == null ? "" : v.toString();
    }

    /** 2026年11月6日 */
    public static String cnDate(Object v) {
        if (v instanceof LocalDate d) {
            return DateFmt.cn(d);
        }
        if (v instanceof LocalDateTime t) {
            return DateFmt.cn(t.toLocalDate());
        }
        return "";
    }

    /** ¥26,000.00 */
    public static String money(Object v) {
        BigDecimal d = toDecimal(v);
        return d == null ? "" : "¥" + new DecimalFormat("#,##0.00").format(d.setScale(2, RoundingMode.HALF_UP));
    }

    /** 26,000（整数时不带小数），否则保留 2 位。 */
    public static String num(Object v) {
        BigDecimal d = toDecimal(v);
        if (d == null) {
            return "";
        }
        if (d.stripTrailingZeros().scale() <= 0) {
            return new DecimalFormat("#,##0").format(d);
        }
        return new DecimalFormat("#,##0.00").format(d.setScale(2, RoundingMode.HALF_UP));
    }

    /** 比例 → 百分比文字，0.1 → 10.0% */
    public static String pct(Object v) {
        BigDecimal d = toDecimal(v);
        if (d == null) {
            return "";
        }
        return d.multiply(Money.HUNDRED).setScale(1, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    /** 对象转 JSON（HTML 安全），用于内嵌 &lt;script type="application/json"&gt;。 */
    public static String json(Object v) {
        return JsonUtil.toJson(v);
    }

    public static boolean contains(Collection<?> c, Object v) {
        if (c == null || v == null) {
            return false;
        }
        if (c.contains(v)) {
            return true;
        }
        String s = v.toString();
        return c.stream().anyMatch(x -> x != null && x.toString().equals(s));
    }

    private static BigDecimal toDecimal(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof BigDecimal d) {
            return d;
        }
        if (v instanceof Number n) {
            return new BigDecimal(n.toString());
        }
        try {
            return new BigDecimal(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
