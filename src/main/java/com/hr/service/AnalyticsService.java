package com.hr.service;

import com.hr.dao.AchievementDao;
import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.GradeConfigDao;
import com.hr.dao.PerfCycleDao;
import com.hr.dao.PerfRatingDao;
import com.hr.dao.SalaryChangeDao;
import com.hr.dao.SalaryDao;
import com.hr.dao.SpecialRewardDao;
import com.hr.dao.StockGrantDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.calc.CurvePoint;
import com.hr.model.dto.view.AnalyticsData;
import com.hr.model.dto.view.CompositionRow;
import com.hr.model.dto.view.EmpBrief;
import com.hr.model.dto.view.EmployeeRow;
import com.hr.model.dto.view.NameValue;
import com.hr.model.dto.view.Series;
import com.hr.model.entity.Department;
import com.hr.model.entity.Employee;
import com.hr.model.entity.GradeConfig;
import com.hr.model.entity.PerfCycle;
import com.hr.model.entity.PerfRating;
import com.hr.model.entity.Salary;
import com.hr.model.entity.SpecialReward;
import com.hr.model.entity.StockGrant;
import com.hr.model.enums.RewardType;
import com.hr.service.rule.PayHistory;
import com.hr.service.rule.VestingCalculator;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 分析图表（R8）：所选员工（最多 8 人，必须都在职）的薪资比例、薪资构成、薪资曲线、绩效曲线、业绩曲线。 */
public class AnalyticsService {
    public static final int MAX_PICK = 8;
    private static final int CYCLES = 4;

    private final EmployeeDao employees;
    private final DepartmentDao departments;
    private final SalaryDao salaries;
    private final SalaryChangeDao changes;
    private final PerfCycleDao cycles;
    private final PerfRatingDao ratings;
    private final AchievementDao achievements;
    private final GradeConfigDao grades;
    private final SpecialRewardDao rewards;
    private final StockGrantDao grants;
    private final ConfigService config;

    public AnalyticsService(EmployeeDao employees, DepartmentDao departments, SalaryDao salaries,
                            SalaryChangeDao changes, PerfCycleDao cycles, PerfRatingDao ratings,
                            AchievementDao achievements, GradeConfigDao grades, SpecialRewardDao rewards,
                            StockGrantDao grants, ConfigService config) {
        this.employees = employees;
        this.departments = departments;
        this.salaries = salaries;
        this.changes = changes;
        this.cycles = cycles;
        this.ratings = ratings;
        this.achievements = achievements;
        this.grades = grades;
        this.rewards = rewards;
        this.grants = grants;
        this.config = config;
    }

    /** 选人列表：在职员工（页面按部门分组）。 */
    public List<EmployeeRow> pickable(LoginUser mgr) {
        requireManager(mgr);
        return Db.read(c -> employees.listActive(c, null, null));
    }

    public AnalyticsData data(List<Integer> empNos, LoginUser mgr) {
        requireManager(mgr);
        if (empNos == null || empNos.isEmpty()) {
            throw new BizException("请至少选择 1 名员工");
        }
        if (empNos.size() > MAX_PICK) {
            throw new BizException("最多选择 " + MAX_PICK + " 名员工");
        }
        LocalDate today = LocalDate.now();
        int year = today.getYear();
        BigDecimal price = config.stockPrice();
        return Db.read(c -> {
            Map<Integer, Employee> byNo = new HashMap<>();
            for (Employee e : employees.findActiveByEmpNos(c, empNos)) {
                byNo.put(e.getEmpNo(), e);
            }
            if (byNo.size() != empNos.size()) {
                throw new ForbiddenException("所选员工须全部在职");
            }
            Map<Integer, String> deptNames = new HashMap<>();
            for (Department d : departments.findAll(c)) {
                deptNames.put(d.getId(), d.getName());
            }
            Map<Integer, Salary> sal = salaries.findByEmpNos(c, empNos);
            Map<Integer, List<com.hr.model.entity.SalaryChange>> hist = changes.listByEmps(c, empNos);
            Map<Integer, List<SpecialReward>> granted = rewards.listGrantedByEmps(c, empNos);
            Map<Integer, List<StockGrant>> stock = grants.listByEmps(c, empNos);
            List<PerfCycle> recent = new ArrayList<>(cycles.recentClosed(c, CYCLES));
            Collections.reverse(recent);
            List<Integer> cycleIds = new ArrayList<>();
            for (PerfCycle p : recent) {
                cycleIds.add(p.getId());
            }
            Map<String, Integer> scoreOf = new HashMap<>();
            for (GradeConfig g : grades.findAll(c)) {
                scoreOf.put(g.getGrade(), g.getScore());
            }
            Map<String, Integer> score = new HashMap<>();
            for (PerfRating r : ratings.listByEmpsAndCycles(c, empNos, cycleIds)) {
                score.put(r.getEmpNo() + ":" + r.getCycleId(), scoreOf.get(r.getGrade()));
            }
            Map<String, Integer> count = new HashMap<>();
            for (int[] row : achievements.confirmedCounts(c, empNos, cycleIds)) {
                count.put(row[0] + ":" + row[1], row[2]);
            }

            AnalyticsData d = new AnalyticsData();
            for (PerfCycle p : recent) {
                d.getCycles().add(p.getName());
            }
            for (Integer no : empNos) {
                Employee e = byNo.get(no);
                Salary s = sal.get(no);
                String name = e.getName();
                d.getEmployees().add(new EmpBrief(no, name, deptNames.get(e.getDeptId()), e.getLevelCode()));
                BigDecimal base = s == null ? Money.ZERO : s.getBaseMonthly();
                d.getSalaryShare().add(new NameValue(name, base));

                CompositionRow comp = new CompositionRow();
                comp.setName(name);
                comp.setBase(s == null ? Money.ZERO : Money.mul(s.getBaseMonthly(), s.getMonthsPerYear()));
                comp.setAllowance(s == null ? Money.ZERO : Money.mul(s.getAllowance(), Money.TWELVE));
                List<SpecialReward> rs = granted.getOrDefault(no, List.of());
                comp.setBonus(sumRewards(rs, RewardType.BONUS, year));
                comp.setCash(sumRewards(rs, RewardType.CASH, year));
                int shares = 0;
                for (StockGrant g : stock.getOrDefault(no, List.of())) {
                    shares += VestingCalculator.vestedSharesIn(g, year, null);
                }
                comp.setStock(Money.mul(BigDecimal.valueOf(shares), price));
                d.getComposition().add(comp);

                Series curve = new Series();
                curve.setEmpNo(no);
                curve.setName(name);
                List<Object[]> pts = new ArrayList<>();
                for (CurvePoint p : PayHistory.of(hist.getOrDefault(no, List.of())).curve()) {
                    pts.add(new Object[]{p.getDate().toString(), p.getValue()});
                }
                if (s != null) {
                    pts.add(new Object[]{today.toString(), s.getBaseMonthly()});
                }
                curve.setPoints(pts);
                d.getSalaryCurves().add(curve);

                Series perf = new Series();
                perf.setEmpNo(no);
                perf.setName(name);
                List<Integer> scores = new ArrayList<>();
                Series ach = new Series();
                ach.setEmpNo(no);
                ach.setName(name);
                List<Integer> counts = new ArrayList<>();
                for (Integer cid : cycleIds) {
                    scores.add(score.get(no + ":" + cid));
                    counts.add(count.getOrDefault(no + ":" + cid, 0));
                }
                perf.setScores(scores);
                ach.setCounts(counts);
                d.getPerfCurves().add(perf);
                d.getAchievementCounts().add(ach);
            }
            return d;
        });
    }

    private static BigDecimal sumRewards(List<SpecialReward> rs, RewardType type, int year) {
        BigDecimal sum = BigDecimal.ZERO;
        for (SpecialReward r : rs) {
            if (r.getType() == type && r.getGrantedAt() != null && r.getGrantedAt().getYear() == year) {
                sum = sum.add(r.getAmount());
            }
        }
        return Money.of(sum);
    }

    private static void requireManager(LoginUser u) {
        if (u == null || !u.isManager()) {
            throw new ForbiddenException();
        }
    }
}
