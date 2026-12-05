package com.hr.service.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hr.model.dto.view.Badge;
import com.hr.model.dto.view.TimelineEvent;
import com.hr.model.enums.TimelineKind;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class TenureCalculatorTest {

    @Test
    void oneDayBeforeFirstAnniversary() {
        List<Badge> b = TenureCalculator.badges(LocalDate.parse("2025-11-06"), LocalDate.parse("2026-11-05"));
        assertFalse(b.get(0).isLit());
        assertEquals(1, b.get(0).getDaysLeft());
        assertEquals("一年香", b.get(0).getName());
    }

    @Test
    void firstAnniversaryLightsUpOnTheDay() {
        List<Badge> b = TenureCalculator.badges(LocalDate.parse("2025-11-06"), LocalDate.parse("2026-11-06"));
        assertTrue(b.get(0).isLit());
        assertEquals(0, b.get(0).getDaysLeft());
    }

    @Test
    void fiveYearsStill25DaysAway() {
        List<Badge> b = TenureCalculator.badges(LocalDate.parse("2021-12-01"), LocalDate.parse("2026-11-06"));
        assertTrue(b.get(0).isLit());
        assertTrue(b.get(1).isLit());
        assertFalse(b.get(2).isLit());
        assertEquals(25, b.get(2).getDaysLeft());
        assertEquals("五年陈", b.get(2).getName());
    }

    @Test
    void anniversariesUpToToday() {
        List<TimelineEvent> e = TenureCalculator.anniversaries(LocalDate.parse("2021-12-01"), LocalDate.parse("2026-11-06"));
        assertEquals(4, e.size());
        assertEquals(TimelineKind.ANNIV, e.get(0).getKind());
        assertEquals(LocalDate.parse("2025-12-01"), e.get(3).getDate());
    }
}
