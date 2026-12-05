package com.hr.service.rule;

import com.hr.model.dto.calc.AdjustCheck;
import com.hr.model.entity.JobLevel;
import com.hr.model.entity.MeritCell;
import com.hr.model.enums.Bucket;
import com.hr.model.enums.CrZone;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 调薪决策台的计算口径：CR、建议区间、校验规则 V1–V5（V6–V8 依赖数据库，在 SalaryService 中校验）。 */
public final class MeritCalculator {
    private MeritCalculator() {
    }

    /** CR = 当前月薪 ÷ 职级中位值，保留 2 位小数。 */
    public static BigDecimal cr(BigDecimal base, JobLevel level) {
        return base.divide(level.getSalaryMid(), 2, RoundingMode.HALF_UP);
    }

    /** 建议区间 = 调薪矩阵[绩效桶][CR 区间]；没有评级（bucket 为空）时不给建议。 */
    public static Optional<MeritCell> suggest(Bucket bucket, CrZone zone, List<MeritCell> matrix) {
        if (bucket == null || zone == null || matrix == null) {
            return Optional.empty();
        }
        return matrix.stream().filter(m -> m.getBucket() == bucket && m.getCrZone() == zone).findFirst();
    }

    public static boolean levelChanged(AdjustCheck c) {
        return !c.oldLevel().getCode().equals(c.newLevel().getCode());
    }

    /** V5：有评级且涨幅不在建议区间内，或职级有变化时，理由必填。 */
    public static boolean reasonRequired(AdjustCheck c) {
        BigDecimal pct = Money.raisePct(c.oldBase(), c.newBase());
        boolean offSuggestion = c.suggestion() != null && !c.suggestion().contains(pct);
        return levelChanged(c) || offSuggestion;
    }

    /** 校验 V1–V5，返回违规提示列表；为空表示通过。 */
    public static List<String> validate(AdjustCheck c) {
        List<String> v = new ArrayList<>();
        int cmp = c.newBase().compareTo(c.oldBase());
        if (cmp < 0) {
            v.add("不支持降薪");
        }
        if (cmp == 0 && !levelChanged(c)) {
            v.add("没有任何变化");
        }
        if (c.newLevel().getRankOrder() < c.oldLevel().getRankOrder()) {
            v.add("不支持降级");
        }
        if (!c.newLevel().contains(c.newBase())) {
            v.add("新月薪超出 " + c.newLevel().getCode() + " 带宽（" + c.newLevel().getSalaryMin().toPlainString()
                    + "～" + c.newLevel().getSalaryMax().toPlainString() + "），需同时调整职级");
        }
        if (reasonRequired(c) && (c.reason() == null || c.reason().isBlank())) {
            v.add("请填写调薪理由");
        }
        return v;
    }
}
