package com.hr.util;

import jakarta.servlet.http.HttpSession;
import java.io.Serializable;

/** 存在 session 里的一次性提示（PRG 跳转后显示一次即清除）。 */
public class Flash implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String KEY = "flash";

    private final String type;
    private final String msg;

    public Flash(String type, String msg) {
        this.type = type;
        this.msg = msg;
    }

    public static void success(HttpSession s, String msg) {
        s.setAttribute(KEY, new Flash("success", msg));
    }

    public static void error(HttpSession s, String msg) {
        s.setAttribute(KEY, new Flash("error", msg));
    }

    public static void info(HttpSession s, String msg) {
        s.setAttribute(KEY, new Flash("info", msg));
    }

    /** 取出并清除；没有时返回 null。 */
    public static Flash take(HttpSession s) {
        if (s == null) {
            return null;
        }
        Object f = s.getAttribute(KEY);
        if (f != null) {
            s.removeAttribute(KEY);
        }
        return f instanceof Flash fl ? fl : null;
    }

    public String getType() {
        return type;
    }

    public String getMsg() {
        return msg;
    }
}
