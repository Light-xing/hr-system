package com.hr.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** CSRF token：登录时生成并存进 session；表单带 _csrf 字段，fetch 带 X-CSRF-Token 请求头。 */
public final class Csrf {
    public static final String SESSION_KEY = "csrfToken";
    public static final String PARAM = "_csrf";
    public static final String HEADER = "X-CSRF-Token";
    private static final SecureRandom RND = new SecureRandom();

    private Csrf() {
    }

    public static String newToken() {
        byte[] b = new byte[32];
        RND.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    /** 常量时间比较，避免按字节提前返回带来的时序差异。 */
    public static boolean matches(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}
