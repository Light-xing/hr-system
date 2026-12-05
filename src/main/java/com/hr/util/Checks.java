package com.hr.util;

import com.hr.exception.BizException;
import java.util.regex.Pattern;

/** Service 层的输入校验工具（不依赖 Servlet API）。 */
public final class Checks {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\- ]{5,20}$");
    private static final Pattern USERNAME = Pattern.compile("^[a-z][a-z0-9_]{2,29}$");

    private Checks() {
    }

    public static String required(String v, String label) {
        if (v == null || v.isBlank()) {
            throw new BizException("请填写" + label);
        }
        return v.strip();
    }

    public static void maxLen(String v, int max, String label) {
        if (v != null && v.length() > max) {
            throw new BizException(label + "不能超过 " + max + " 个字");
        }
    }

    public static void email(String v) {
        if (v != null && !EMAIL.matcher(v).matches()) {
            throw new BizException("邮箱格式不正确");
        }
    }

    public static void phone(String v, String label) {
        if (v != null && !PHONE.matcher(v).matches()) {
            throw new BizException(label + "格式不正确");
        }
    }

    /** 用户名：小写字母开头，3～30 位小写字母、数字或下划线。 */
    public static void username(String v) {
        if (v == null || !USERNAME.matcher(v).matches()) {
            throw new BizException("用户名须以小写字母开头，由 3～30 位小写字母、数字或下划线组成");
        }
    }
}
