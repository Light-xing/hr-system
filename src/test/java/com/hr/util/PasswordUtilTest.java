package com.hr.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hr.exception.BizException;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class PasswordUtilTest {

    @Test
    void hashAndCheck() {
        String h = PasswordUtil.hash("Demo@2026");
        assertEquals(60, h.length());
        assertTrue(PasswordUtil.check("Demo@2026", h));
        assertFalse(PasswordUtil.check("demo@2026", h));
    }

    @Test
    void missingHashOrPasswordNeverMatches() {
        assertFalse(PasswordUtil.check("anything", null));
        assertFalse(PasswordUtil.check(null, PasswordUtil.hash("x")));
        assertFalse(PasswordUtil.check("x", "not-a-bcrypt-hash"));
    }

    @RepeatedTest(20)
    void tempPasswordIsTenCharsWithLetterAndDigitAndNoLookalikes() {
        String p = PasswordUtil.tempPassword();
        assertEquals(10, p.length());
        assertTrue(p.chars().anyMatch(Character::isLetter));
        assertTrue(p.chars().anyMatch(Character::isDigit));
        assertTrue(p.chars().noneMatch(ch -> "0O1lIo".indexOf(ch) >= 0), p);
    }

    @Test
    void newPasswordRules() {
        assertThrows(BizException.class, () -> PasswordUtil.validateNew("old12345", "short1"));
        assertThrows(BizException.class, () -> PasswordUtil.validateNew("old12345", "onlyletters"));
        assertThrows(BizException.class, () -> PasswordUtil.validateNew("old12345", "1234567890"));
        assertThrows(BizException.class, () -> PasswordUtil.validateNew("Same1234", "Same1234"));
        assertDoesNotThrow(() -> PasswordUtil.validateNew("old12345", "NewPass2026"));
    }
}
