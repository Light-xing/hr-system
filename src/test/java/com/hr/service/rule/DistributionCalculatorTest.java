package com.hr.service.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hr.model.dto.calc.Distribution;
import com.hr.model.enums.Bucket;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DistributionCalculatorTest {
    private static final Map<Bucket, BigDecimal> TARGET = Map.of(
            Bucket.HIGH, new BigDecimal("0.20"), Bucket.MID, new BigDecimal("0.70"), Bucket.LOW, new BigDecimal("0.10"));
    private static final BigDecimal TOL = new BigDecimal("0.05");

    static List<Bucket> of(int high, int mid, int low) {
        List<Bucket> l = new ArrayList<>();
        for (int i = 0; i < high; i++) {
            l.add(Bucket.HIGH);
        }
        for (int i = 0; i < mid; i++) {
            l.add(Bucket.MID);
        }
        for (int i = 0; i < low; i++) {
            l.add(Bucket.LOW);
        }
        return l;
    }

    @Test
    void tenPeople361FlagsHighAndMid() {
        Distribution d = DistributionCalculator.compute(of(3, 6, 1), TARGET, TOL);
        assertTrue(d.isFlagged(Bucket.HIGH));
        assertTrue(d.isFlagged(Bucket.MID));
        assertFalse(d.isFlagged(Bucket.LOW));
        assertEquals(10, d.getTotal());
    }

    @Test
    void exact271FlagsNothing() {
        Distribution d = DistributionCalculator.compute(of(4, 14, 2), TARGET, TOL);
        assertFalse(d.isAnyFlagged());
    }

    @Test
    void deviationExactlyFivePointsIsNotFlagged() {
        Distribution d = DistributionCalculator.compute(of(5, 14, 1), TARGET, TOL);
        assertEquals(0, new BigDecimal("0.05").compareTo(d.getDeviation().get("HIGH")));
        assertFalse(d.isFlagged(Bucket.HIGH));
        assertFalse(d.isFlagged(Bucket.LOW));
    }

    @Test
    void deviationAboveFivePointsIsFlagged() {
        // 7/20 = 0.35，偏离 0.15
        Distribution d = DistributionCalculator.compute(of(7, 12, 1), TARGET, TOL);
        assertTrue(d.isFlagged(Bucket.HIGH));
    }

    @Test
    void emptyScopeFlagsNothingAndDoesNotThrow() {
        Distribution d = DistributionCalculator.compute(List.of(), TARGET, TOL);
        assertEquals(0, d.getTotal());
        assertFalse(d.isAnyFlagged());
    }
}
