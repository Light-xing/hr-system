package com.hr.service;

import com.hr.dao.AchievementDao;
import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.GradeConfigDao;
import com.hr.dao.JobLevelDao;
import com.hr.dao.MeritMatrixDao;
import com.hr.dao.PerfCycleDao;
import com.hr.dao.PerfRatingDao;
import com.hr.dao.SalaryBudgetDao;
import com.hr.dao.SalaryChangeDao;
import com.hr.dao.SalaryDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.AdjustCmd;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.PayItemsCmd;
import com.hr.model.dto.calc.AdjustCheck;
import com.hr.model.dto.view.CandidateRow;
import com.hr.model.dto.view.CycleGradeRow;
import com.hr.model.dto.view.DeskView;
import com.hr.model.dto.view.PayItemRow;
import com.hr.model.entity.Department;
import com.hr.model.entity.Employee;
import com.hr.model.entity.GradeConfig;
import com.hr.model.entity.JobLevel;
import com.hr.model.entity.MeritCell;
import com.hr.model.entity.PerfCycle;
import com.hr.model.entity.PerfRating;
import com.hr.model.entity.Salary;
import com.hr.model.entity.SalaryBudget;
import com.hr.model.entity.SalaryChange;
import com.hr.model.enums.Bucket;
import com.hr.model.enums.ChangeType;
import com.hr.model.enums.CrZone;
import com.hr.service.rule.MeritCalculator;
import com.hr.util.Checks;
import com.hr.util.DateFmt;
import com.hr.util.JsonUtil;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 调薪决策台（D + F1）与 HR 薪酬构成维护。
 * 调薪轮次 = 最近一个已关闭的绩效周期；部门预算在事务外生成，事务内加锁顺序固定为 员工 → 薪资 → 预算。
 */
public class SalaryService {
    private static final BigDecimal MIN_MONTHS = new BigDecimal("12");
    private static final BigDecimal MAX_MONTHS = new BigDecimal("18");
    private static final BigDecimal MAX_ALLOWANCE = new BigDecimal("1000000");

    private final EmployeeDao employees;
    private final SalaryDao salaries;
    private final SalaryChangeDao changes;
    private final JobLevelDao levels;
    private final MeritMatrixDao matrix;
    private final GradeConfigDao grades;
    private final PerfCycleDao cycles;
    private final PerfRatingDao ratings;
    private final SalaryBudgetDao budgets;
    private final AchievementDao achievements;
    private final DepartmentDao departments;
    private final PackageService packages;
    private final ConfigService config;

    public SalaryService(EmployeeDao employees, SalaryDao salaries, SalaryChangeDao changes, JobLevelDao levels,
                         MeritMatrixDao matrix, GradeConfigDao grades, PerfCycleDao cycles, PerfRatingDao ratings,
                         SalaryBudgetDao budgets, AchievementDao achievements, DepartmentDao departments,
                         PackageService packages, ConfigService config) {
        this.employees = employees;
        this.salaries = salaries;
        this.changes = changes;
        this.levels = levels;
        this.matrix = matrix;
        this.grades = grades;
        this.cycles = cycles;
        this.ratings = ratings;
        this.budgets = budgets;
        this.achievements = achievements;
        this.departments = departments;
        this.packages = packages;
        this.config = config;
    }

    // ------------------------------------------------------------------ 调薪候选

    /** 调薪候选：在职员工（排除本人），按 CR 从低到高排序，并给出本轮建议区间。 */
    public List<CandidateRow> candidates(LoginUser mgr, Integer deptId) {
        requireManager(mgr);
        return Db.read(c -> {
            PerfCycle round = cycles.findLatestClosed(c).orElse(null);
            List<Employee> emps = employees.listActiveEntities(c, deptId).stream()
                    .filter(e -> e.getEmpNo() != mgr.getEmpNo()).collect(Collectors.toList());
            List<Integer> nos = emps.stream().map(Employee::getEmpNo).collect(Collectors.toList());
            Map<Integer, Salary> sal = salaries.findByEmpNos(c, nos);
            Map<String, JobLevel> lv = levels.findAll(c).stream()
                    .collect(Collectors.toMap(JobLevel::getCode, l -> l));
            Map<String, GradeConfig> gc = gradeMap(grades.findAll(c));
            List<MeritCell> cells = matrix.findAll(c);
            Map<Integer, String> deptNames = deptNames(departments.findAll(c));
            Map<Integer, PerfRating> rated = new HashMap<>();
            if (round != null) {
                for (PerfRating r : ratings.listByCycle(c, round.getId())) {
                    rated.put(r.getEmpNo(), r);
                }
            }
            List<CandidateRow> rows = new ArrayList<>();
            for (Employee e : emps) {
                Salary s = sal.get(e.getEmpNo());
                JobLevel l = lv.get(e.getLevelCode());
                if (s == null || l == null) {
                    continue;
                }
                CandidateRow r = new CandidateRow();
                r.setEmpNo(e.getEmpNo());
                r.setName(e.getName());
                r.setDeptId(e.getDeptId());
                r.setDeptName(deptNames.get(e.getDeptId()));
                r.setPosition(e.getPosition());
                r.setLevelCode(e.getLevelCode());
                r.setBaseMonthly(s.getBaseMonthly());
                BigDecimal cr = MeritCalculator.cr(s.getBaseMonthly(), l);
                r.setCr(cr);
                r.setCrZone(CrZone.of(cr));
                PerfRating pr = rated.get(e.getEmpNo());
                if (pr != null && gc.containsKey(pr.getGrade())) {
                    GradeConfig g = gc.get(pr.getGrade());
                    r.setGrade(g.getGrade());
                    r.setGradeLabel(g.getLabel());
                    r.setBucket(g.getBucket());
                    MeritCalculator.suggest(g.getBucket(), r.getCrZone(), cells).ifPresent(m -> {
                        r.setSuggestMin(m.getMinPct());
                        r.setSuggestMax(m.getMaxPct());
                    });
                }
                rows.add(r);
            }
            rows.sort(Comparator.comparing(CandidateRow::getCr).thenComparingInt(CandidateRow::getEmpNo));
            return rows;
        });
    }

    /** 某员工的调薪记录（新的在前），供管理者的只读档案使用。 */
    public List<SalaryChange> history(int empNo, LoginUser mgr) {
        requireManager(mgr);
        return Db.read(c -> {
            List<SalaryChange> l = new ArrayList<>(changes.listByEmp(c, empNo));
            Collections.reverse(l);
            return l;
        });
    }

    public PerfCycle reviewCycle() {
        return Db.read(c -> cycles.findLatestClosed(c).orElse(null));
    }

    public List<Department> departments() {
        return Db.read(departments::findAll);
    }

    // ------------------------------------------------------------------ 调薪决策台

    /** 装配调薪决策台：默认可见区 + 折叠区（历史调薪、带宽明细、总包构成、近 4 期绩效）。 */
    public DeskView loadDesk(int empNo, LoginUser mgr) {
        requireManager(mgr);
        if (empNo == mgr.getEmpNo()) {
            throw new ForbiddenException("不能给自己调薪");
        }
        PerfCycle round = reviewCycle();
        Employee pre = Db.read(c -> employees.findActive(c, empNo))
                .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
        if (round != null) {
            // 预算快照必须在事务之外生成，避免 INSERT…SELECT 的共享锁与并发调薪形成死锁
            Db.read(c -> budgets.ensure(c, pre.getDeptId(), round.getId(), config.budgetRatio()));
        }
        DeskView v = Db.read(c -> {
            Employee e = employees.findActive(c, empNo)
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            Salary s = salaries.find(c, empNo).orElseThrow(() -> new NotFoundException("没有薪资档案"));
            List<JobLevel> all = levels.findAll(c);
            JobLevel cur = all.stream().filter(l -> l.getCode().equals(e.getLevelCode())).findFirst()
                    .orElseThrow(() -> new NotFoundException("职级不存在"));
            Map<String, GradeConfig> gc = gradeMap(grades.findAll(c));
            List<MeritCell> cells = matrix.findAll(c);

            DeskView d = new DeskView();
            d.setEmployee(e);
            d.setDeptName(departments.findById(c, e.getDeptId()).map(Department::getName).orElse(""));
            d.setTenureText(DateFmt.tenure(e.getHireDate(), LocalDate.now()));
            d.setSalary(s);
            d.setLevel(cur);
            d.setLevels(all.stream().filter(l -> l.getRankOrder() >= cur.getRankOrder())
                    .collect(Collectors.toList()));
            d.setReviewCycle(round);
            BigDecimal cr = MeritCalculator.cr(s.getBaseMonthly(), cur);
            d.setCr(cr);
            d.setCrZone(CrZone.of(cr));
            if (round != null) {
                PerfRating r = ratings.find(c, round.getId(), empNo).orElse(null);
                d.setRating(r);
                if (r != null && gc.containsKey(r.getGrade())) {
                    GradeConfig g = gc.get(r.getGrade());
                    d.setGradeLabel(g.getLabel());
                    d.setBucket(g.getBucket());
                    d.setSuggestion(MeritCalculator.suggest(g.getBucket(), d.getCrZone(), cells).orElse(null));
                }
                d.setBudget(budgets.find(c, e.getDeptId(), round.getId()).orElse(null));
            }
            List<SalaryChange> hist = new ArrayList<>(changes.listByEmp(c, empNo));
            Collections.reverse(hist);
            d.setHistory(hist);
            d.setRecentRatings(recentGrades(c, empNo, gc));
            d.setCanSubmit(round != null && d.getBudget() != null);
            d.setBlockReason(round == null ? "暂无已关闭的绩效周期，暂不能调薪" : null);
            d.setPageJson(JsonUtil.toJson(pageData(d, cells)));
            return d;
        });
        v.setPackageSummary(packages.summary(empNo));
        return v;
    }

    private List<CycleGradeRow> recentGrades(java.sql.Connection c, int empNo, Map<String, GradeConfig> gc)
            throws java.sql.SQLException {
        List<PerfCycle> recent = cycles.recentClosed(c, 4);
        List<Integer> ids = recent.stream().map(PerfCycle::getId).collect(Collectors.toList());
        Map<Integer, String> gradeOf = new HashMap<>();
        for (PerfRating r : ratings.listByEmpsAndCycles(c, List.of(empNo), ids)) {
            gradeOf.put(r.getCycleId(), r.getGrade());
        }
        Map<Integer, Integer> countOf = new HashMap<>();
        for (int[] row : achievements.confirmedCounts(c, List.of(empNo), ids)) {
            countOf.put(row[1], row[2]);
        }
        List<CycleGradeRow> out = new ArrayList<>();
        for (PerfCycle p : recent) {
            CycleGradeRow row = new CycleGradeRow();
            row.setCycleId(p.getId());
            row.setCycleName(p.getName());
            String g = gradeOf.get(p.getId());
            if (g != null && gc.containsKey(g)) {
                row.setGrade(g);
                row.setGradeLabel(gc.get(g).getLabel());
                row.setBucket(gc.get(g).getBucket());
                row.setScore(gc.get(g).getScore());
            }
            row.setConfirmedCount(countOf.getOrDefault(p.getId(), 0));
            out.add(row);
        }
        return out;
    }

    /** 内嵌到调薪台页面的 JSON：前端据此实时计算涨幅、带宽位置、建议命中与预算占用（只做预览）。 */
    private static Map<String, Object> pageData(DeskView d, List<MeritCell> cells) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("empNo", d.getEmployee().getEmpNo());
        m.put("version", d.getSalary().getVersion());
        m.put("oldBase", d.getSalary().getBaseMonthly());
        m.put("levelCode", d.getLevel().getCode());
        m.put("levelRank", d.getLevel().getRankOrder());
        List<Map<String, Object>> lv = new ArrayList<>();
        for (JobLevel l : d.getLevels()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("code", l.getCode());
            x.put("title", l.getTitle());
            x.put("track", l.getTrack());
            x.put("rank", l.getRankOrder());
            x.put("min", l.getSalaryMin());
            x.put("mid", l.getSalaryMid());
            x.put("max", l.getSalaryMax());
            lv.add(x);
        }
        m.put("levels", lv);
        m.put("cr", d.getCr());
        m.put("crZone", d.getCrZone());
        m.put("grade", d.getRating() == null ? null : d.getRating().getGrade());
        m.put("bucket", d.getBucket());
        List<Map<String, Object>> mx = new ArrayList<>();
        for (MeritCell cell : cells) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("bucket", cell.getBucket());
            x.put("crZone", cell.getCrZone());
            x.put("minPct", cell.getMinPct());
            x.put("maxPct", cell.getMaxPct());
            mx.add(x);
        }
        m.put("matrix", mx);
        if (d.getSuggestion() != null) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("minPct", d.getSuggestion().getMinPct());
            s.put("maxPct", d.getSuggestion().getMaxPct());
            m.put("suggestion", s);
        } else {
            m.put("suggestion", null);
        }
        if (d.getBudget() != null) {
            Map<String, Object> b = new LinkedHashMap<>();
            b.put("total", d.getBudget().getTotalAmount());
            b.put("used", d.getBudget().getUsedAmount());
            m.put("budget", b);
        } else {
            m.put("budget", null);
        }
        m.put("canSubmit", d.isCanSubmit());
        m.put("step", 100);
        return m;
    }

    /** 提交调薪：前端传来的建议区间、涨幅一概不用，后端全部重新计算。 */
    public void adjust(AdjustCmd cmd, LoginUser mgr) {
        requireManager(mgr);
        if (cmd.getEmpNo() == mgr.getEmpNo()) {
            throw new ForbiddenException("不能给自己调薪");
        }
        if (cmd.getNewBase() == null) {
            throw new BizException("请填写新月薪");
        }
        String reason = cmd.getReason() == null || cmd.getReason().isBlank() ? null : cmd.getReason().strip();
        Checks.maxLen(reason, 200, "调薪理由");
        PerfCycle round = reviewCycle();
        if (round == null) {
            throw new BizException("暂无已关闭的绩效周期，暂不能调薪");
        }
        Employee pre = Db.read(c -> employees.findActive(c, cmd.getEmpNo()))
                .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
        Db.read(c -> budgets.ensure(c, pre.getDeptId(), round.getId(), config.budgetRatio()));

        Db.tx(c -> {
            // 加锁顺序：员工 → 薪资 → 预算
            Employee e = employees.lockActive(c, cmd.getEmpNo())
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            Salary s = salaries.lock(c, cmd.getEmpNo()).orElseThrow(() -> new NotFoundException("没有薪资档案"));
            if (s.getVersion() != cmd.getExpectedVersion()) {
                throw new BizException("数据已被他人修改，请刷新后重试");
            }
            JobLevel oldL = levels.find(c, e.getLevelCode()).orElseThrow(() -> new BizException("职级不存在"));
            String newCode = cmd.getNewLevel() == null || cmd.getNewLevel().isBlank() ? e.getLevelCode()
                    : cmd.getNewLevel();
            JobLevel newL = levels.find(c, newCode).orElseThrow(() -> new BizException("职级不存在"));
            PerfRating rating = ratings.find(c, round.getId(), e.getEmpNo()).orElse(null);
            Bucket bucket = null;
            if (rating != null) {
                bucket = grades.find(c, rating.getGrade()).map(GradeConfig::getBucket).orElse(null);
            }
            BigDecimal oldBase = s.getBaseMonthly();
            CrZone zone = CrZone.of(MeritCalculator.cr(oldBase, oldL));
            MeritCell suggestion = MeritCalculator.suggest(bucket, zone, matrix.findAll(c)).orElse(null);
            BigDecimal newBase = Money.of(cmd.getNewBase());
            List<String> violations = MeritCalculator.validate(
                    new AdjustCheck(oldBase, newBase, oldL, newL, suggestion, reason));
            if (!violations.isEmpty()) {
                throw new BizException(String.join("；", violations));
            }

            BigDecimal delta = newBase.subtract(oldBase);
            SalaryBudget b = budgets.lock(c, e.getDeptId(), round.getId())
                    .orElseThrow(() -> new BizException("部门调薪预算尚未生成，请刷新后重试"));
            if (b.getUsedAmount().add(delta).compareTo(b.getTotalAmount()) > 0) {
                throw new BizException("超出部门调薪预算（剩余 ¥" + b.getRemaining().toPlainString() + "）");
            }
            if (delta.signum() > 0 && budgets.addUsed(c, b.getId(), delta) == 0) {
                throw new BizException("超出部门调薪预算");
            }
            if (salaries.updateBase(c, e.getEmpNo(), newBase, cmd.getExpectedVersion()) == 0) {
                throw new BizException("数据已被他人修改，请刷新后重试");
            }
            boolean levelChanged = !oldL.getCode().equals(newL.getCode());
            if (levelChanged) {
                employees.updateLevel(c, e.getEmpNo(), newL.getCode());
            }
            SalaryChange sc = new SalaryChange();
            sc.setEmpNo(e.getEmpNo());
            sc.setChangeType(levelChanged ? ChangeType.PROMOTION : ChangeType.ADJUST);
            sc.setCycleId(round.getId());
            sc.setOldBase(oldBase);
            sc.setNewBase(newBase);
            sc.setOldLevel(oldL.getCode());
            sc.setNewLevel(newL.getCode());
            sc.setOldAllowance(s.getAllowance());
            sc.setNewAllowance(s.getAllowance());
            sc.setOldMonths(s.getMonthsPerYear());
            sc.setNewMonths(s.getMonthsPerYear());
            sc.setRaisePct(Money.raisePct(oldBase, newBase));
            sc.setReason(reason);
            sc.setOperatorEmpNo(mgr.getEmpNo());
            sc.setEffectiveDate(LocalDate.now());
            changes.insert(c, sc);
            return null;
        });
    }

    // ------------------------------------------------------------------ HR：薪酬构成

    /** HR 的薪酬构成列表：不含基本月薪。 */
    public List<PayItemRow> listPayItems(Integer deptId, String keyword) {
        return Db.read(c -> salaries.listPayItems(c, deptId, keyword));
    }

    /** HR 维护补贴与 N 薪：锁薪资行、校验版本，更新后写一条 PAY_ITEMS 快照。 */
    public void updatePayItems(PayItemsCmd cmd, LoginUser hr) {
        if (hr == null || !hr.isHr()) {
            throw new ForbiddenException();
        }
        if (cmd.getEmpNo() == hr.getEmpNo()) {
            throw new ForbiddenException("不能调整自己的薪酬构成");
        }
        if (cmd.getAllowance() == null || cmd.getMonthsPerYear() == null) {
            throw new BizException("请填写补贴和 N 薪");
        }
        BigDecimal allowance = Money.of(cmd.getAllowance());
        if (allowance.signum() < 0 || allowance.compareTo(MAX_ALLOWANCE) >= 0) {
            throw new BizException("补贴须在 0～1,000,000 之间");
        }
        BigDecimal months = cmd.getMonthsPerYear().setScale(1, java.math.RoundingMode.HALF_UP);
        if (months.compareTo(MIN_MONTHS) < 0 || months.compareTo(MAX_MONTHS) > 0) {
            throw new BizException("N 薪须在 12～18 之间");
        }
        String reason = Checks.required(cmd.getReason(), "调整原因");
        Checks.maxLen(reason, 200, "调整原因");
        Db.tx(c -> {
            Employee e = employees.lockActive(c, cmd.getEmpNo())
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            Salary s = salaries.lock(c, cmd.getEmpNo()).orElseThrow(() -> new NotFoundException("没有薪资档案"));
            if (s.getVersion() != cmd.getExpectedVersion()) {
                throw new BizException("数据已被他人修改，请刷新后重试");
            }
            if (s.getAllowance().compareTo(allowance) == 0 && s.getMonthsPerYear().compareTo(months) == 0) {
                throw new BizException("没有任何变化");
            }
            if (salaries.updatePayItems(c, e.getEmpNo(), allowance, months, cmd.getExpectedVersion()) == 0) {
                throw new BizException("数据已被他人修改，请刷新后重试");
            }
            SalaryChange sc = new SalaryChange();
            sc.setEmpNo(e.getEmpNo());
            sc.setChangeType(ChangeType.PAY_ITEMS);
            sc.setOldBase(s.getBaseMonthly());
            sc.setNewBase(s.getBaseMonthly());
            sc.setOldLevel(e.getLevelCode());
            sc.setNewLevel(e.getLevelCode());
            sc.setOldAllowance(s.getAllowance());
            sc.setNewAllowance(allowance);
            sc.setOldMonths(s.getMonthsPerYear());
            sc.setNewMonths(months);
            sc.setReason(reason);
            sc.setOperatorEmpNo(hr.getEmpNo());
            sc.setEffectiveDate(LocalDate.now());
            changes.insert(c, sc);
            return null;
        });
    }

    private static Map<String, GradeConfig> gradeMap(List<GradeConfig> list) {
        Map<String, GradeConfig> m = new LinkedHashMap<>();
        for (GradeConfig g : list) {
            m.put(g.getGrade(), g);
        }
        return m;
    }

    private static Map<Integer, String> deptNames(List<Department> list) {
        Map<Integer, String> m = new HashMap<>();
        for (Department d : list) {
            m.put(d.getId(), d.getName());
        }
        return m;
    }

    private static void requireManager(LoginUser u) {
        if (u == null || !u.isManager()) {
            throw new ForbiddenException();
        }
    }
}
