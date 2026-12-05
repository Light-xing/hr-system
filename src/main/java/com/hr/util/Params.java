package com.hr.util;

import com.hr.exception.BizException;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 请求参数解析与基础校验（只在 Web 层使用）。格式错误统一抛 BizException。 */
public final class Params {
    private static final java.util.regex.Pattern DECIMAL = java.util.regex.Pattern.compile("^[+-]?(\\d{1,15}(\\.\\d{1,8})?|\\.\\d{1,8})$");
    private Params() {
    }

    /** 去掉首尾空白；空串视为 null。 */
    public static String str(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null) {
            return null;
        }
        v = v.strip();
        return v.isEmpty() ? null : v;
    }

    /** 可选文本，超长时报错。 */
    public static String text(HttpServletRequest req, String name, String label, int maxLen) {
        String v = str(req, name);
        if (v != null && v.length() > maxLen) {
            throw new BizException(label + "不能超过 " + maxLen + " 个字");
        }
        return v;
    }

    public static String requiredText(HttpServletRequest req, String name, String label, int maxLen) {
        String v = text(req, name, label, maxLen);
        if (v == null) {
            throw new BizException("请填写" + label);
        }
        return v;
    }

    public static int requiredInt(HttpServletRequest req, String name, String label) {
        Integer v = optionalInt(req, name, label);
        if (v == null) {
            throw new BizException("请填写" + label);
        }
        return v;
    }

    public static Integer optionalInt(HttpServletRequest req, String name, String label) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        try {
            return Integer.valueOf(v);
        } catch (NumberFormatException e) {
            throw bad(label);
        }
    }

    /** 可选整数，格式不对时按“未提供”处理（用于筛选条件）。 */
    public static Integer filterInt(HttpServletRequest req, String name) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        try {
            return Integer.valueOf(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static BigDecimal decimal(HttpServletRequest req, String name, String label) {
        BigDecimal v = optionalDecimal(req, name, label);
        if (v == null) {
            throw new BizException("请填写" + label);
        }
        return v;
    }

    public static BigDecimal optionalDecimal(HttpServletRequest req, String name, String label) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        // 只接受普通十进制写法：new BigDecimal("1e999999999") 合法，但后续 setScale 会分配天文数字大小的整数
        String plain = v.replace(",", "");
        if (!DECIMAL.matcher(plain).matches()) {
            throw bad(label);
        }
        return new BigDecimal(plain);
    }

    public static LocalDate date(HttpServletRequest req, String name, String label) {
        LocalDate v = optionalDate(req, name, label);
        if (v == null) {
            throw new BizException("请填写" + label);
        }
        return v;
    }

    public static LocalDate optionalDate(HttpServletRequest req, String name, String label) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw bad(label);
        }
    }

    public static <E extends Enum<E>> E enumOf(HttpServletRequest req, String name, Class<E> type, String label) {
        E v = optionalEnum(req, name, type, label);
        if (v == null) {
            throw new BizException("请选择" + label);
        }
        return v;
    }

    public static <E extends Enum<E>> E optionalEnum(HttpServletRequest req, String name, Class<E> type,
                                                     String label) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, v);
        } catch (IllegalArgumentException e) {
            throw bad(label);
        }
    }

    /** 筛选用枚举：取值非法时按“未提供”处理。 */
    public static <E extends Enum<E>> E filterEnum(HttpServletRequest req, String name, Class<E> type) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, v);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 整数列表：支持同名多值（ids=1&amp;ids=2）和逗号分隔（ids=1,2）两种写法，自动去重。 */
    public static List<Integer> intList(HttpServletRequest req, String name, String label) {
        String[] values = req.getParameterValues(name);
        List<Integer> out = new ArrayList<>();
        if (values == null) {
            return out;
        }
        for (String raw : values) {
            for (String part : raw.split(",")) {
                String p = part.strip();
                if (p.isEmpty()) {
                    continue;
                }
                try {
                    Integer n = Integer.valueOf(p);
                    if (!out.contains(n)) {
                        out.add(n);
                    }
                } catch (NumberFormatException e) {
                    throw bad(label);
                }
            }
        }
        return out;
    }

    /** 同名多值的原样列表（保持顺序和位置，用于与另一个数组按下标对应）。 */
    public static List<String> strList(HttpServletRequest req, String name) {
        String[] values = req.getParameterValues(name);
        return values == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(values));
    }

    /** 复选框：取值为 1 / true / on / yes 时为真。 */
    public static boolean bool(HttpServletRequest req, String name) {
        String v = str(req, name);
        return v != null && (v.equals("1") || v.equalsIgnoreCase("true") || v.equalsIgnoreCase("on")
                || v.equalsIgnoreCase("yes"));
    }

    private static BizException bad(String label) {
        return new BizException("参数格式不正确：" + label);
    }
}
