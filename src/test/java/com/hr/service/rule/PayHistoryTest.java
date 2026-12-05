package com.hr.service.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hr.model.dto.calc.CurvePoint;
import com.hr.model.dto.calc.MonthlyPay;
import com.hr.model.entity.SalaryChange;
import com.hr.model.enums.ChangeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

class PayHistoryTest {
    private static int seq = 1;

    static SalaryChange snap(String date, ChangeType type, String base, String allowance, String months) {
        SalaryChange s = new SalaryChange();
        s.setId(seq++);
        s.setChangeType(type);
        s.setEffectiveDate(LocalDate.parse(date));
        s.setNewBase(new BigDecimal(base));
        s.setNewAllowance(new BigDecimal(allowance));
        s.setNewMonths(new BigDecimal(months));
        s.setNewLevel("P6");
        return s;
    }

    /** 01 文档 §5.7 的示例快照。 */
    private static PayHistory sample() {
        return PayHistory.of(List.of(
                snap("2025-10-01", ChangeType.PROMOTION, "31000", "1500", "14"),
                snap("2023-03-01", ChangeType.ONBOARD, "20000", "1000", "13"),
                snap("2024-04-01", ChangeType.ADJUST, "23000", "1000", "13"),
                snap("2025-01-01", ChangeType.PAY_ITEMS, "23000", "1500", "14")));
    }

    @Test
    void effectiveDayTakesNewValueAndDayBeforeTakesOld() {
        PayHistory h = sample();
        assertEquals(0, new BigDecimal("23000").compareTo(h.stateAt(LocalDate.parse("2024-04-01")).orElseThrow().getNewBase()));
        assertEquals(0, new BigDecimal("20000").compareTo(h.stateAt(LocalDate.parse("2024-03-31")).orElseThrow().getNewBase()));
        assertTrue(h.stateAt(LocalDate.parse("2023-02-28")).isEmpty());
    }

    @Test
    void monthlySeriesIsContinuousAcrossYears() {
        List<MonthlyPay> ms = sample().monthly(YearMonth.of(2024, 11), YearMonth.of(2025, 2));
        assertEquals(4, ms.size());
        assertEquals(YearMonth.of(2024, 11), ms.get(0).getYearMonth());
        assertEquals(YearMonth.of(2024, 12), ms.get(1).getYearMonth());
        assertEquals(YearMonth.of(2025, 1), ms.get(2).getYearMonth());
        assertEquals(YearMonth.of(2025, 2), ms.get(3).getYearMonth());
        assertEquals(0, new BigDecimal("1000").compareTo(ms.get(1).getAllowance()));
        assertEquals(0, new BigDecimal("1500").compareTo(ms.get(2).getAllowance()));
    }

    @Test
    void averageWithOnlyOnboardUsesWindowAsDenominator() {
        PayHistory h = PayHistory.of(List.of(snap("2026-06-01", ChangeType.ONBOARD, "20000", "1000", "13")));
        assertEquals(new BigDecimal("21000.00"), h.averageMonthly(LocalDate.parse("2026-09-30"), 4));
    }

    @Test
    void averageCountsMonthEndState() {
        // 2024-11 ~ 2025-10：前 2 个月 24000，中间 9 个月 24500，最后 1 个月 32500
        BigDecimal avg = sample().averageMonthly(LocalDate.parse("2025-10-31"), 12);
        BigDecimal expected = new BigDecimal(24000 * 2 + 24500 * 9 + 32500).divide(new BigDecimal(12), 2,
                java.math.RoundingMode.HALF_UP);
        assertEquals(expected, avg);
    }

    @Test
    void curveSkipsSnapshotsWithoutBaseChange() {
        List<CurvePoint> c = sample().curve();
        assertEquals(3, c.size());
        assertEquals(LocalDate.parse("2023-03-01"), c.get(0).getDate());
        assertEquals(LocalDate.parse("2025-10-01"), c.get(2).getDate());
    }

    @Test
    void yearCashAddsExtraMonthsProRata() {
        PayHistory h = PayHistory.of(List.of(snap("2026-07-01", ChangeType.ONBOARD, "12000", "0", "13")));
        // 7～12 月共 6 个月：6 × 12000 + (13 − 12) × 12000 × 6 / 12 = 78000
        assertEquals(new BigDecimal("78000.00"), h.yearCash(2026, null));
        assertFalse(h.isEmpty());
    }
}
