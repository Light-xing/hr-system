package com.hr.service.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hr.model.dto.calc.SeveranceInput;
import com.hr.model.dto.calc.SeveranceResult;
import com.hr.model.enums.ResignType;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SeveranceCalculatorTest {
    private static final BigDecimal SOCIAL = new BigDecimal("12000");

    static BigDecimal n(String hire, String last) {
        return SeveranceCalculator.serviceN(LocalDate.parse(hire), LocalDate.parse(last));
    }

    static SeveranceResult calc(String hire, String last, ResignType type, String avg, String lastMonth) {
        LocalDate h = LocalDate.parse(hire);
        LocalDate l = LocalDate.parse(last);
        return SeveranceCalculator.calculate(new SeveranceInput(h, l, type, new BigDecimal(avg),
                SeveranceCalculator.windowMonths(h, l), new BigDecimal(lastMonth), SOCIAL));
    }

    @Test
    void serviceYears() {
        assertEquals(new BigDecimal("4.0"), n("2023-03-01", "2026-09-30"));
        assertEquals(new BigDecimal("3.5"), n("2023-03-01", "2026-05-31"));
        assertEquals(new BigDecimal("3.0"), n("2023-03-01", "2026-02-28"));
        assertEquals(new BigDecimal("0.5"), n("2026-07-15", "2026-09-30"));
        assertEquals(new BigDecimal("16.0"), n("2011-01-01", "2026-09-30"));
    }

    @Test
    void windowIsCappedAt12AndCountsPartialMonths() {
        assertEquals(3, SeveranceCalculator.windowMonths(LocalDate.parse("2026-07-15"), LocalDate.parse("2026-09-30")));
        assertEquals(12, SeveranceCalculator.windowMonths(LocalDate.parse("2023-03-01"), LocalDate.parse("2026-09-30")));
    }

    @Test
    void resignPaysNothing() {
        SeveranceResult r = calc("2023-03-01", "2026-09-30", ResignType.RESIGN, "20000", "20000");
        assertEquals(new BigDecimal("0.00"), r.getCompensation());
    }

    @Test
    void mutualPaysN() {
        SeveranceResult r = calc("2023-03-01", "2026-09-30", ResignType.MUTUAL, "20000", "20000");
        assertEquals(new BigDecimal("80000.00"), r.getCompensation());
        assertFalse(r.isCapped());
    }

    @Test
    void layoffWithoutNoticeAddsOneMonth() {
        SeveranceResult r = calc("2023-03-01", "2026-09-30", ResignType.LAYOFF_NO_NOTICE, "20000", "21500");
        assertEquals(new BigDecimal("80000.00"), r.getSeverancePay());
        assertEquals(new BigDecimal("21500.00"), r.getNoticePay());
        assertEquals(new BigDecimal("101500.00"), r.getCompensation());
    }

    @Test
    void illegalPaysDouble() {
        SeveranceResult r = calc("2023-03-01", "2026-09-30", ResignType.ILLEGAL, "20000", "20000");
        assertEquals(new BigDecimal("160000.00"), r.getCompensation());
        assertEquals(2, r.getMultiplier());
    }

    @Test
    void highEarnerIsCappedAtThreeTimesSocialAndTwelveYears() {
        SeveranceResult r = calc("2011-01-01", "2026-09-30", ResignType.MUTUAL, "50000", "50000");
        assertTrue(r.isCapped());
        assertEquals(new BigDecimal("16.0"), r.getRawN());
        assertEquals(0, new BigDecimal("12").compareTo(r.getServiceN()));
        assertEquals(new BigDecimal("36000.00"), r.getBaseUsed());
        assertEquals(new BigDecimal("432000.00"), r.getCompensation());
    }

    @Test
    void justBelowCapIsNotCapped() {
        SeveranceResult r = calc("2011-01-01", "2026-09-30", ResignType.MUTUAL, "36000", "36000");
        assertFalse(r.isCapped());
        assertEquals(new BigDecimal("16.0"), r.getServiceN());
    }

    @Test
    void stepsDescribeTheCalculation() {
        SeveranceResult r = calc("2023-03-01", "2026-09-30", ResignType.LAYOFF_NO_NOTICE, "20000", "21500");
        assertTrue(r.getSteps().size() >= 5);
        assertTrue(r.getSteps().get(r.getSteps().size() - 1).startsWith("合计"));
    }
}
