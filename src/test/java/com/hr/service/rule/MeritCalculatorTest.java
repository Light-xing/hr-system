package com.hr.service.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hr.model.dto.calc.AdjustCheck;
import com.hr.model.entity.JobLevel;
import com.hr.model.entity.MeritCell;
import com.hr.model.enums.Bucket;
import com.hr.model.enums.CrZone;
import com.hr.model.enums.Track;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class MeritCalculatorTest {

    static JobLevel level(String code, int rank, String min, String mid, String max) {
        JobLevel l = new JobLevel();
        l.setCode(code);
        l.setTrack(Track.P);
        l.setRankOrder(rank);
        l.setSalaryMin(new BigDecimal(min));
        l.setSalaryMid(new BigDecimal(mid));
        l.setSalaryMax(new BigDecimal(max));
        return l;
    }

    static MeritCell cell(Bucket b, CrZone z, String min, String max) {
        MeritCell m = new MeritCell();
        m.setBucket(b);
        m.setCrZone(z);
        m.setMinPct(new BigDecimal(min));
        m.setMaxPct(new BigDecimal(max));
        return m;
    }

    private static final JobLevel P6 = level("P6", 2, "20000", "27000", "34000");
    private static final JobLevel P7 = level("P7", 3, "30000", "40000", "50000");
    private static final MeritCell HIGH_MID = cell(Bucket.HIGH, CrZone.MID, "0.1000", "0.1500");

    @Test
    void crZoneBoundaries() {
        assertEquals(CrZone.LOW, CrZone.of(new BigDecimal("0.89")));
        assertEquals(CrZone.MID, CrZone.of(new BigDecimal("0.90")));
        assertEquals(CrZone.MID, CrZone.of(new BigDecimal("1.10")));
        assertEquals(CrZone.HIGH, CrZone.of(new BigDecimal("1.11")));
    }

    @Test
    void crIsBaseOverMidRoundedTo2() {
        assertEquals(new BigDecimal("0.96"), MeritCalculator.cr(new BigDecimal("26000"), P6));
    }

    @Test
    void noRatingMeansNoSuggestion() {
        assertTrue(MeritCalculator.suggest(null, CrZone.MID, List.of(HIGH_MID)).isEmpty());
        assertTrue(MeritCalculator.suggest(Bucket.HIGH, CrZone.MID, List.of(HIGH_MID)).isPresent());
    }

    @Test
    void v1DecreaseIsRejected() {
        List<String> v = MeritCalculator.validate(new AdjustCheck(new BigDecimal("26000"), new BigDecimal("25000"),
                P6, P6, HIGH_MID, "理由"));
        assertTrue(v.contains("不支持降薪"), v.toString());
    }

    @Test
    void v4OutOfBandIsRejected() {
        List<String> v = MeritCalculator.validate(new AdjustCheck(new BigDecimal("33000"), new BigDecimal("35000"),
                P6, P6, null, "理由"));
        assertTrue(v.stream().anyMatch(s -> s.contains("带宽")), v.toString());
    }

    @Test
    void v5OffSuggestionWithoutReasonIsRejected() {
        // 26000 → 26520 涨幅 2%，不在 10%～15% 区间
        List<String> v = MeritCalculator.validate(new AdjustCheck(new BigDecimal("26000"), new BigDecimal("26520"),
                P6, P6, HIGH_MID, " "));
        assertTrue(v.contains("请填写调薪理由"), v.toString());
    }

    @Test
    void offSuggestionWithReasonPasses() {
        List<String> v = MeritCalculator.validate(new AdjustCheck(new BigDecimal("26000"), new BigDecimal("26520"),
                P6, P6, HIGH_MID, "项目奖金已覆盖"));
        assertTrue(v.isEmpty(), v.toString());
    }

    @Test
    void withinSuggestionNeedsNoReason() {
        // 26000 → 28600 涨幅 10%，命中建议
        List<String> v = MeritCalculator.validate(new AdjustCheck(new BigDecimal("26000"), new BigDecimal("28600"),
                P6, P6, HIGH_MID, null));
        assertTrue(v.isEmpty(), v.toString());
    }

    @Test
    void promotionRequiresReasonAndDemotionIsRejected() {
        List<String> promote = MeritCalculator.validate(new AdjustCheck(new BigDecimal("33000"),
                new BigDecimal("36000"), P6, P7, HIGH_MID, null));
        assertTrue(promote.contains("请填写调薪理由"), promote.toString());
        List<String> demote = MeritCalculator.validate(new AdjustCheck(new BigDecimal("33000"),
                new BigDecimal("33000"), P7, P6, null, "x"));
        assertTrue(demote.contains("不支持降级"), demote.toString());
    }

    @Test
    void noChangeIsRejected() {
        List<String> v = MeritCalculator.validate(new AdjustCheck(new BigDecimal("26000"), new BigDecimal("26000"),
                P6, P6, null, null));
        assertTrue(v.contains("没有任何变化"), v.toString());
    }
}
