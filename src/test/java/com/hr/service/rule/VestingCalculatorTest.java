package com.hr.service.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.hr.model.dto.view.VestingEvent;
import com.hr.model.entity.StockGrant;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class VestingCalculatorTest {

    static StockGrant grant(String date, int shares) {
        StockGrant g = new StockGrant();
        g.setId(1);
        g.setGrantDate(LocalDate.parse(date));
        g.setShares(shares);
        g.setPricePerShare(new BigDecimal("120"));
        g.setVestYears(4);
        return g;
    }

    @Test
    void evenSplit() {
        List<VestingEvent> s = VestingCalculator.schedule(grant("2022-03-01", 1000), LocalDate.parse("2026-11-06"), null);
        assertEquals(4, s.size());
        s.forEach(e -> assertEquals(250, e.getShares()));
    }

    @Test
    void remainderGoesToLastTranche() {
        List<VestingEvent> s = VestingCalculator.schedule(grant("2022-03-01", 1001), LocalDate.parse("2026-11-06"), null);
        assertEquals(250, s.get(0).getShares());
        assertEquals(250, s.get(1).getShares());
        assertEquals(250, s.get(2).getShares());
        assertEquals(251, s.get(3).getShares());
    }

    @Test
    void leapDayGrantVestsOnFeb28() {
        List<VestingEvent> s = VestingCalculator.schedule(grant("2024-02-29", 1000), LocalDate.parse("2026-11-06"), null);
        assertEquals(LocalDate.parse("2025-02-28"), s.get(0).getVestDate());
    }

    @Test
    void leavingBeforeSecondAnniversaryForfeitsTranches2To4() {
        List<VestingEvent> s = VestingCalculator.schedule(grant("2022-03-01", 1000), LocalDate.parse("2026-11-06"),
                LocalDate.parse("2024-02-28"));
        assertEquals(VestingCalculator.VESTED, s.get(0).getStatus());
        assertEquals(VestingCalculator.FORFEITED, s.get(1).getStatus());
        assertEquals(VestingCalculator.FORFEITED, s.get(2).getStatus());
        assertEquals(VestingCalculator.FORFEITED, s.get(3).getStatus());
    }

    @Test
    void beforeFirstAnniversaryEverythingIsPending() {
        List<VestingEvent> s = VestingCalculator.schedule(grant("2026-03-01", 1000), LocalDate.parse("2027-02-28"), null);
        s.forEach(e -> assertEquals(VestingCalculator.PENDING, e.getStatus()));
    }

    @Test
    void vestedSharesInYear() {
        StockGrant g = grant("2023-06-01", 1001);
        assertEquals(250, VestingCalculator.vestedSharesIn(g, 2024, null));
        assertEquals(251, VestingCalculator.vestedSharesIn(g, 2027, null));
        assertEquals(0, VestingCalculator.vestedSharesIn(g, 2026, LocalDate.parse("2025-12-31")));
    }
}
