package com.hr.service.rule;

import com.hr.model.dto.calc.Distribution;
import com.hr.model.enums.Bucket;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/** 271 强制分布：实际占比、与目标的偏离、是否超出容忍度（严格大于才标红）。 */
public final class DistributionCalculator {
    private static final BigDecimal ZERO4 = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

    private DistributionCalculator() {
    }

    public static Distribution compute(List<Bucket> rated, Map<Bucket, BigDecimal> target, BigDecimal tolerance) {
        Distribution d = new Distribution();
        int n = rated == null ? 0 : rated.size();
        d.setTotal(n);
        d.setTolerance(tolerance);
        for (Bucket b : Bucket.values()) {
            int count = n == 0 ? 0 : (int) rated.stream().filter(x -> x == b).count();
            BigDecimal t = target.getOrDefault(b, BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP);
            BigDecimal actual = n == 0 ? ZERO4
                    : BigDecimal.valueOf(count).divide(BigDecimal.valueOf(n), 4, RoundingMode.HALF_UP);
            BigDecimal dev = n == 0 ? ZERO4 : actual.subtract(t);
            boolean flagged = n > 0 && dev.abs().compareTo(tolerance) > 0;
            d.getCounts().put(b.name(), count);
            d.getActual().put(b.name(), actual);
            d.getTarget().put(b.name(), t);
            d.getDeviation().put(b.name(), dev);
            d.getFlagged().put(b.name(), flagged);
        }
        return d;
    }
}
