package com.hr.service.rule;

import com.hr.model.dto.calc.SeveranceInput;
import com.hr.model.dto.calc.SeveranceResult;
import com.hr.model.enums.ResignType;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.Period;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/**
 * 离职补偿（演示口径，不构成法律意见）：
 * N = 工龄（满 1 年计 1；余数满 6 个月计 1，不满 6 个月计 0.5）；
 * 基数 = 离职前 k 个月平均月工资，高于 3 倍社平时按 3 倍计且 N 最多 12；
 * 补偿 = N × 基数 × 倍数 + 代通知金。
 */
public final class SeveranceCalculator {
    private static final BigDecimal HALF = new BigDecimal("0.5");
    private static final BigDecimal THREE = new BigDecimal("3");
    private static final BigDecimal TWELVE = new BigDecimal("12");

    private SeveranceCalculator() {
    }

    /** 工龄 N：p = Period.between(入职日, 最后工作日 + 1 天)。 */
    public static BigDecimal serviceN(LocalDate hire, LocalDate lastDay) {
        Period p = Period.between(hire, lastDay.plusDays(1));
        BigDecimal n = BigDecimal.valueOf(p.getYears());
        if (p.getMonths() >= 6) {
            n = n.add(BigDecimal.ONE);
        } else if (p.getMonths() > 0 || p.getDays() > 0) {
            n = n.add(HALF);
        }
        return n.setScale(1);
    }

    /** 平均工资窗口 k = min(12, 在职自然月数)，入职月和离职月都算一个月。 */
    public static int windowMonths(LocalDate hire, LocalDate lastDay) {
        long months = ChronoUnit.MONTHS.between(YearMonth.from(hire), YearMonth.from(lastDay)) + 1;
        return (int) Math.max(1, Math.min(12, months));
    }

    public static SeveranceResult calculate(SeveranceInput in) {
        if (in.lastDay().isBefore(in.hireDate())) {
            throw new IllegalArgumentException("最后工作日早于入职日期");
        }
        ResignType type = in.type();
        Period p = Period.between(in.hireDate(), in.lastDay().plusDays(1));
        BigDecimal rawN = serviceN(in.hireDate(), in.lastDay());
        BigDecimal avg = Money.of(in.avgMonthly());
        BigDecimal cap = Money.of(in.socialAvgWage().multiply(THREE));
        boolean capped = avg.compareTo(cap) > 0;
        BigDecimal base = capped ? cap : avg;
        BigDecimal n = capped ? rawN.min(TWELVE.setScale(1)) : rawN;
        int mult = type.getMultiplier();
        BigDecimal severance = Money.of(n.multiply(base).multiply(BigDecimal.valueOf(mult)));
        BigDecimal notice = type.isNoticePay() ? Money.of(in.lastMonthPay()) : Money.ZERO;
        BigDecimal total = Money.of(severance.add(notice));

        SeveranceResult r = new SeveranceResult();
        r.setType(type.name());
        r.setTypeLabel(type.getLabel());
        r.setBasis(type.getBasis());
        r.setRawN(rawN);
        r.setServiceN(n);
        r.setWindowMonths(in.windowMonths());
        r.setAvgMonthly(avg);
        r.setCapLine(cap);
        r.setCapped(capped);
        r.setBaseUsed(base);
        r.setMultiplier(mult);
        r.setSeverancePay(severance);
        r.setNoticePay(notice);
        r.setCompensation(total);

        r.getSteps().add("工龄：" + in.hireDate() + " 至 " + in.lastDay() + "，共 " + p.getYears() + " 年 "
                + p.getMonths() + " 个月 " + p.getDays() + " 天，N = " + rawN.toPlainString());
        r.getSteps().add("月工资基数：离职前 " + in.windowMonths() + " 个月平均（月薪 + 补贴 + 期间奖金）= " + yuan(avg));
        if (capped) {
            r.getSteps().add("封顶：高于 3 倍社平月工资 " + yuan(cap) + "，基数按 " + yuan(cap) + " 计，N 最多 12，取 N = "
                    + n.toPlainString());
        } else {
            r.getSteps().add("封顶线 3 倍社平月工资 " + yuan(cap) + "，未触发");
        }
        if (mult == 0) {
            r.getSteps().add(type.getLabel() + "（" + type.getBasis() + "）：无经济补偿");
        } else {
            String what = mult == 2 ? "赔偿金" : "经济补偿";
            r.getSteps().add(type.getLabel() + "（" + type.getBasis() + "）：" + what + " = " + n.toPlainString()
                    + " × " + yuan(base) + " × " + mult + " = " + yuan(severance));
        }
        if (type.isNoticePay()) {
            r.getSteps().add("代通知金：最后一个月工资（月薪 + 补贴）= " + yuan(notice));
        }
        r.getSteps().add("合计：" + yuan(total));
        return r;
    }

    private static String yuan(BigDecimal v) {
        return "¥" + new DecimalFormat("#,##0.00").format(v);
    }
}
