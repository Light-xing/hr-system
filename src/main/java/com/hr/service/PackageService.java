package com.hr.service;

import com.hr.dao.EmployeeDao;
import com.hr.dao.SalaryChangeDao;
import com.hr.dao.SalaryDao;
import com.hr.dao.SpecialRewardDao;
import com.hr.dao.StockGrantDao;
import com.hr.dao.support.Db;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.view.PackageView;
import com.hr.model.dto.view.PayItem;
import com.hr.model.dto.view.VestingEvent;
import com.hr.model.dto.view.YearTotal;
import com.hr.model.entity.Employee;
import com.hr.model.entity.Salary;
import com.hr.model.entity.SpecialReward;
import com.hr.model.entity.StockGrant;
import com.hr.model.enums.RewardType;
import com.hr.service.rule.PayHistory;
import com.hr.service.rule.VestingCalculator;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 我的总包（F3）：当年预计总包 = 月薪 × N + 补贴 × 12 + 当年已发放的现金与绩效奖金 + 当年归属股数 × 估值。
 * empNo 一律由调用方从 session 取（/me/package/data 不接受工号参数）。
 */
public class PackageService {
    private static final int MAX_YEARS = 8;

    private final SalaryDao salaries;
    private final SalaryChangeDao changes;
    private final SpecialRewardDao rewards;
    private final StockGrantDao grants;
    private final EmployeeDao employees;
    private final ConfigService config;

    public PackageService(SalaryDao salaries, SalaryChangeDao changes, SpecialRewardDao rewards,
                          StockGrantDao grants, EmployeeDao employees, ConfigService config) {
        this.salaries = salaries;
        this.changes = changes;
        this.rewards = rewards;
        this.grants = grants;
        this.employees = employees;
        this.config = config;
    }

    /** 完整视图：构成、归属计划、历年总包。 */
    public PackageView view(int empNo) {
        return build(empNo, true);
    }

    /** 摘要：只有构成和合计（调薪台折叠区使用）。 */
    public PackageView summary(int empNo) {
        return build(empNo, false);
    }

    private PackageView build(int empNo, boolean full) {
        LocalDate today = LocalDate.now();
        int year = today.getYear();
        BigDecimal price = config.stockPrice();
        return Db.read(c -> {
            Salary s = salaries.find(c, empNo).orElseThrow(() -> new NotFoundException("没有薪资档案"));
            Employee e = employees.findByEmpNo(c, empNo).orElseThrow(NotFoundException::new);
            List<SpecialReward> granted = rewards.listGrantedByEmp(c, empNo);
            List<StockGrant> gs = grants.listByEmp(c, empNo);

            PackageView v = new PackageView();
            v.setYear(year);
            v.setBaseMonthly(s.getBaseMonthly());
            v.setAllowance(s.getAllowance());
            v.setMonthsPerYear(s.getMonthsPerYear());
            v.setLevelCode(e.getLevelCode());
            v.setStockPrice(price);

            BigDecimal basePart = Money.mul(s.getBaseMonthly(), s.getMonthsPerYear());
            BigDecimal allowancePart = Money.mul(s.getAllowance(), Money.TWELVE);
            BigDecimal bonus = sumRewards(granted, RewardType.BONUS, year);
            BigDecimal cash = sumRewards(granted, RewardType.CASH, year);
            BigDecimal stock = Money.mul(BigDecimal.valueOf(vestedShares(gs, year)), price);
            v.getComposition().add(new PayItem("base", "月薪 × " + s.getMonthsPerYear().stripTrailingZeros()
                    .toPlainString() + " 薪", basePart));
            v.getComposition().add(new PayItem("allowance", "补贴 × 12", allowancePart));
            v.getComposition().add(new PayItem("bonus", "绩效奖金", bonus));
            v.getComposition().add(new PayItem("cash", "特别奖励", cash));
            v.getComposition().add(new PayItem("stock", "股票归属", stock));
            BigDecimal total = Money.of(basePart.add(allowancePart).add(bonus).add(cash).add(stock));
            v.setTotal(total);

            if (full) {
                for (StockGrant g : gs) {
                    for (VestingEvent ev : VestingCalculator.schedule(g, today, null)) {
                        ev.setValue(Money.mul(BigDecimal.valueOf(ev.getShares()), price));
                        v.getVesting().add(ev);
                    }
                }
                PayHistory history = PayHistory.of(changes.listByEmp(c, empNo));
                int firstYear = Math.max(e.getHireDate().getYear(), year - MAX_YEARS + 1);
                for (int y = firstYear; y < year; y++) {
                    BigDecimal t = history.yearCash(y, YearMonth.of(y, 12))
                            .add(sumRewards(granted, RewardType.BONUS, y))
                            .add(sumRewards(granted, RewardType.CASH, y))
                            .add(Money.mul(BigDecimal.valueOf(vestedShares(gs, y)), price));
                    v.getYearly().add(new YearTotal(y, Money.of(t), false));
                }
                v.getYearly().add(new YearTotal(year, total, true));
            }
            return v;
        });
    }

    private static BigDecimal sumRewards(List<SpecialReward> granted, RewardType type, int year) {
        BigDecimal sum = BigDecimal.ZERO;
        for (SpecialReward r : granted) {
            if (r.getType() == type && r.getGrantedAt() != null && r.getGrantedAt().getYear() == year) {
                sum = sum.add(r.getAmount());
            }
        }
        return Money.of(sum);
    }

    private static int vestedShares(List<StockGrant> gs, int year) {
        int n = 0;
        for (StockGrant g : gs) {
            n += VestingCalculator.vestedSharesIn(g, year, null);
        }
        return n;
    }
}
