package com.hr.service.rule;

import com.hr.model.dto.calc.CurvePoint;
import com.hr.model.dto.calc.MonthlyPay;
import com.hr.model.entity.SalaryChange;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 薪资快照日志 → 阶梯函数。每条 salary_change 都保存变更后的完整快照，
 * 按生效日排序后，任一天的薪资状态 = 该日及之前的最后一条快照。
 * F1 的历史、F3 的历年总包、F5 的平均工资、R8 的薪资曲线都基于它计算。
 */
public final class PayHistory {
    private final List<SalaryChange> snapshots;

    private PayHistory(List<SalaryChange> snapshots) {
        this.snapshots = snapshots;
    }

    public static PayHistory of(List<SalaryChange> changes) {
        List<SalaryChange> sorted = new ArrayList<>(changes == null ? List.of() : changes);
        sorted.sort(Comparator.comparing(SalaryChange::getEffectiveDate).thenComparingInt(SalaryChange::getId));
        return new PayHistory(Collections.unmodifiableList(sorted));
    }

    public boolean isEmpty() {
        return snapshots.isEmpty();
    }

    public List<SalaryChange> snapshots() {
        return snapshots;
    }

    /** 某一天生效的状态：生效日当天取新值，前一天取旧值；当天之前没有任何快照时为空。 */
    public Optional<SalaryChange> stateAt(LocalDate day) {
        SalaryChange found = null;
        for (SalaryChange s : snapshots) {
            if (s.getEffectiveDate().isAfter(day)) {
                break;
            }
            found = s;
        }
        return Optional.ofNullable(found);
    }

    /** 月度序列：from～to 的每个自然月取月末生效的状态；月末之前还没有快照的月份跳过。 */
    public List<MonthlyPay> monthly(YearMonth from, YearMonth to) {
        List<MonthlyPay> out = new ArrayList<>();
        for (YearMonth m = from; !m.isAfter(to); m = m.plusMonths(1)) {
            YearMonth month = m;
            stateAt(month.atEndOfMonth()).ifPresent(s -> out.add(new MonthlyPay(month, s.getNewBase(),
                    s.getNewAllowance(), s.getNewMonths(), s.getNewLevel())));
        }
        return out;
    }

    /**
     * 以 lastDay 所在月为最后一个月、往前数 months 个自然月，求每月（月薪 + 补贴）的平均值。
     * 分母固定为 months（调用方保证 months 不超过在职月数）。
     */
    public BigDecimal averageMonthly(LocalDate lastDay, int months) {
        if (months <= 0) {
            return Money.ZERO;
        }
        YearMonth end = YearMonth.from(lastDay);
        BigDecimal sum = BigDecimal.ZERO;
        for (MonthlyPay p : monthly(end.minusMonths(months - 1L), end)) {
            sum = sum.add(p.getTotal());
        }
        return Money.div(sum, BigDecimal.valueOf(months));
    }

    /**
     * 某一年的现金收入：Σ（在职月的月薪 + 补贴）+（年末 N − 12）× 年末月薪 × 在职月数 ÷ 12。
     * until 之后的月份不计（当年只算到本月，离职员工只算到离职月）。
     */
    public BigDecimal yearCash(int year, YearMonth until) {
        YearMonth to = YearMonth.of(year, 12);
        if (until != null && until.isBefore(to)) {
            to = until;
        }
        List<MonthlyPay> ms = monthly(YearMonth.of(year, 1), to);
        if (ms.isEmpty()) {
            return Money.ZERO;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (MonthlyPay p : ms) {
            sum = sum.add(p.getTotal());
        }
        MonthlyPay last = ms.get(ms.size() - 1);
        BigDecimal extraMonths = last.getMonthsPerYear().subtract(Money.TWELVE);
        BigDecimal extra = last.getBase().multiply(extraMonths).multiply(BigDecimal.valueOf(ms.size()))
                .divide(Money.TWELVE, 2, RoundingMode.HALF_UP);
        return Money.of(sum.add(extra));
    }

    /** 薪资曲线：月薪发生变化的快照各取一个点（第一条总是包含）。 */
    public List<CurvePoint> curve() {
        List<CurvePoint> out = new ArrayList<>();
        BigDecimal last = null;
        for (SalaryChange s : snapshots) {
            if (last == null || s.getNewBase().compareTo(last) != 0) {
                out.add(new CurvePoint(s.getEffectiveDate(), s.getNewBase()));
                last = s.getNewBase();
            }
        }
        return out;
    }
}
