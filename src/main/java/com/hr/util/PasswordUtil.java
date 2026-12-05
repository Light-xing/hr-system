package com.hr.util;

import com.hr.exception.BizException;
import java.security.SecureRandom;
import org.mindrot.jbcrypt.BCrypt;

/** BCrypt 哈希与校验、临时口令生成、新口令强度校验。 */
public final class PasswordUtil {
    private static final SecureRandom RND = new SecureRandom();
    /** 去掉了 0 O o 1 l I 等容易看错的字符。 */
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String ALPHABET = LETTERS + DIGITS;
    private static final int TEMP_LENGTH = 10;
    /** 用户名不存在时也做一次哈希比对，避免靠响应时间探测账号是否存在。 */
    private static final String DUMMY_HASH = BCrypt.hashpw("dummy-password", BCrypt.gensalt(10));

    private PasswordUtil() {
    }

    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(10));
    }

    public static boolean check(String plain, String hash) {
        if (plain == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(plain, hash == null ? DUMMY_HASH : hash) && hash != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** 生成 10 位临时口令，至少含一个字母和一个数字。 */
    public static String tempPassword() {
        while (true) {
            StringBuilder sb = new StringBuilder(TEMP_LENGTH);
            for (int i = 0; i < TEMP_LENGTH; i++) {
                sb.append(ALPHABET.charAt(RND.nextInt(ALPHABET.length())));
            }
            String s = sb.toString();
            if (hasLetter(s) && hasDigit(s)) {
                return s;
            }
        }
    }

    /** 新口令：8～64 位，同时包含字母和数字，且不能与旧口令相同。 */
    public static void validateNew(String oldPlain, String newPlain) {
        if (newPlain == null || newPlain.length() < 8) {
            throw new BizException("新密码至少 8 位");
        }
        if (newPlain.length() > 64) {
            throw new BizException("新密码不能超过 64 位");
        }
        if (!hasLetter(newPlain) || !hasDigit(newPlain)) {
            throw new BizException("新密码必须同时包含字母和数字");
        }
        if (newPlain.equals(oldPlain)) {
            throw new BizException("新密码不能与旧密码相同");
        }
    }

    /** 只认 ASCII 字母与数字：Character.isLetter 会把汉字也算作字母，“密码密码密码密码1”就能通过强度校验。 */
    private static boolean hasLetter(String s) {
        return s.chars().anyMatch(ch -> (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z'));
    }

    private static boolean hasDigit(String s) {
        return s.chars().anyMatch(ch -> ch >= '0' && ch <= '9');
    }

    /** 生成种子数据用的哈希：java -cp ... com.hr.util.PasswordUtil Demo@2026 */
    public static void main(String[] args) {
        for (String a : args) {
            System.out.println(a + " -> " + hash(a));
        }
    }
}
