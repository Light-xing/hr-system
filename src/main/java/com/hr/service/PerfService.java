package com.hr.service;

import com.hr.dao.AchievementDao;
import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.GradeConfigDao;
import com.hr.dao.PerfCycleDao;
import com.hr.dao.PerfRatingDao;
import com.hr.dao.SalaryDao;
import com.hr.dao.SpecialRewardDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.RateCmd;
import com.hr.model.dto.RatingItem;
import com.hr.model.dto.calc.Distribution;
import com.hr.model.dto.view.CalibrationRow;
import com.hr.model.dto.view.CalibrationView;
import com.hr.model.dto.view.RatingHistoryRow;
import com.hr.model.entity.Achievement;
import com.hr.model.entity.Department;
import com.hr.model.entity.Employee;
import com.hr.model.entity.GradeConfig;
import com.hr.model.entity.PerfCycle;
import com.hr.model.entity.PerfRating;
import com.hr.model.entity.Salary;
import com.hr.model.enums.Bucket;
import com.hr.model.enums.CycleStatus;
import com.hr.service.rule.DistributionCalculator;
import com.hr.util.Checks;
import com.hr.util.JsonUtil;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 绩效周期与定档校准（F2），以及奖金草稿生成（接 R6）。
 * 周期只能单向流转 OPEN → CALIBRATING → CLOSED；同一时间只允许一个 OPEN 周期。
 */
public class PerfService {
    private static final Pattern CYCLE_NAME = Pattern.compile("^\\d{4}H[12]$");
    private static final int SUMMARY_MAX = 120;

    private final PerfCycleDao cycles;
    private final PerfRatingDao ratings;
    private final AchievementDao achievements;
    private final GradeConfigDao grades;
    private final SalaryDao salaries;
    private final SpecialRewardDao rewards;
    private final EmployeeDao employees;
    private final DepartmentDao departments;
    private final ConfigService config;

    public PerfService(PerfCycleDao cycles, PerfRatingDao ratings, AchievementDao achievements,
                       GradeConfigDao grades, SalaryDao salaries, SpecialRewardDao rewards, EmployeeDao employees,
                       DepartmentDao departments, ConfigService config) {
        this.cycles = cycles;
        this.ratings = ratings;
        this.achievements = achievements;
        this.grades = grades;
        this.salaries = salaries;
        this.rewards = rewards;
        this.employees = employees;
        this.departments = departments;
        this.config = config;
    }

    public List<PerfCycle> cycles() {
        return Db.read(cycles::findAll);
    }

    public List<GradeConfig> grades() {
        return Db.read(grades::findAll);
    }

    /** 首页用：校准中 → 开放 → 最近关闭，依次取第一个存在的周期。 */
    public PerfCycle currentCycle() {
        return Db.read(c -> pickDefault(cycles.findAll(c)));
    }

    /** 本人最近一个已关闭周期的绩效（校准中的结果不提前泄露）。 */
    public Optional<RatingHistoryRow> latestRatingOf(int empNo) {
        return ratingHistory(empNo, 1).stream().findFirst();
    }

    public List<RatingHistoryRow> ratingHistory(int empNo, int n) {
        return Db.read(c -> ratings.recentClosed(c, empNo, n));
    }

    /** 新建周期：名称形如 2027H1，唯一；同一时间只能有一个 OPEN 周期。 */
    public void createCycle(String name, LocalDate start, LocalDate end, LoginUser mgr) {
        requireManager(mgr);
        String n = Checks.required(name, "周期名称").toUpperCase();
        if (!CYCLE_NAME.matcher(n).matches()) {
            throw new BizException("周期名称格式应为 2027H1 或 2027H2");
        }
        if (start == null || end == null || !start.isBefore(end)) {
            throw new BizException("开始日期须早于结束日期");
        }
        Db.tx(c -> {
            if (cycles.countByStatus(c, CycleStatus.OPEN) > 0) {
                throw new BizException("已有一个开放中的周期，不能再新建");
            }
            if (cycles.findByName(c, n).isPresent()) {
                throw new BizException("周期 " + n + " 已存在");
            }
            PerfCycle p = new PerfCycle();
            p.setName(n);
            p.setStartDate(start);
            p.setEndDate(end);
            p.setStatus(CycleStatus.OPEN);
            cycles.insert(c, p);
            return null;
        });
    }

    /**
     * 周期流转。两个方向都不可逆，所以遇到下面的情况必须带上 confirmed 才放行：
     * <ul>
     *   <li>开始校准：本周期没有任何业绩（既无待确认也无已确认）。开始校准后员工不能再追加业绩，
     *       周期里谁也定不了档；</li>
     *   <li>关闭：还有在职员工的业绩待 HR 确认（关闭后 HR 不能再审核，这些业绩永远停在待确认），
     *       或还有符合条件（有已确认业绩）但未定档的在职员工。</li>
     * </ul>
     */
    public void moveCycle(int cycleId, CycleStatus to, boolean confirmed, LoginUser mgr) {
        requireManager(mgr);
        if (to == null) {
            throw new BizException("目标状态不正确");
        }
        Db.tx(c -> {
            PerfCycle p = cycles.lock(c, cycleId).orElseThrow(() -> new NotFoundException("周期不存在"));
            if (!p.getStatus().canMoveTo(to)) {
                throw new BizException("周期状态只能按 开放 → 校准中 → 已关闭 单向流转");
            }
            if (!confirmed) {
                if (to == CycleStatus.CALIBRATING && achievementCount(c, cycleId) == 0) {
                    throw new BizException("本周期还没有任何业绩，开始校准后员工将不能再追加，确认后再开始校准");
                }
                if (to == CycleStatus.CLOSED) {
                    int pending = achievements.countPendingInCycle(c, cycleId);
                    int unrated = eligibleUnrated(c, cycleId);
                    if (pending > 0 || unrated > 0) {
                        StringBuilder sb = new StringBuilder();
                        if (pending > 0) {
                            sb.append("还有 ").append(pending).append(" 条业绩待 HR 确认，关闭后将无法再处理；");
                        }
                        if (unrated > 0) {
                            sb.append("还有 ").append(unrated).append(" 名员工有已确认业绩但未定档；");
                        }
                        throw new BizException(sb + "确认后再关闭");
                    }
                }
            }
            if (cycles.moveStatus(c, cycleId, p.getStatus(), to) == 0) {
                throw new BizException("周期状态已变化，请刷新");
            }
            return null;
        });
    }

    /** 周期内“还有处理价值”的业绩条数：在职员工待确认的 + 已确认的。 */
    private int achievementCount(java.sql.Connection c, int cycleId) throws java.sql.SQLException {
        int confirmed = achievements.confirmedCountByEmp(c, cycleId).values().stream().mapToInt(Integer::intValue).sum();
        return confirmed + achievements.countPendingInCycle(c, cycleId);
    }

    private int eligibleUnrated(java.sql.Connection c, int cycleId) throws java.sql.SQLException {
        Map<Integer, Integer> confirmed = achievements.confirmedCountByEmp(c, cycleId);
        Set<Integer> rated = new HashSet<>();
        for (PerfRating r : ratings.listByCycle(c, cycleId)) {
            rated.add(r.getEmpNo());
        }
        int n = 0;
        for (Employee e : employees.listActiveEntities(c, null)) {
            if (confirmed.getOrDefault(e.getEmpNo(), 0) > 0 && !rated.contains(e.getEmpNo())) {
                n++;
            }
        }
        return n;
    }

    /** 校准页：员工表（已确认业绩、等级、可否定档）+ 实际分布与目标分布。 */
    public CalibrationView calibration(Integer cycleId, Integer deptId, LoginUser mgr) {
        requireManager(mgr);
        Map<Bucket, BigDecimal> target = config.targetDistribution();
        BigDecimal tol = config.tolerance();
        return Db.read(c -> {
            List<PerfCycle> all = cycles.findAll(c);
            CalibrationView v = new CalibrationView();
            v.setCycles(all);
            v.setDepartments(departments.findAll(c));
            v.setDeptId(deptId);
            List<GradeConfig> gs = grades.findAll(c);
            v.setGrades(gs);
            PerfCycle cycle = cycleId == null ? pickDefault(all)
                    : all.stream().filter(p -> p.getId() == cycleId).findFirst()
                    .orElseThrow(() -> new NotFoundException("周期不存在"));
            v.setCycle(cycle);
            if (cycle == null) {
                v.setDistribution(DistributionCalculator.compute(List.of(), target, tol));
                v.setPageJson(JsonUtil.toJson(pageData(v, target, tol)));
                return v;
            }
            Map<String, GradeConfig> gc = new LinkedHashMap<>();
            for (GradeConfig g : gs) {
                gc.put(g.getGrade(), g);
            }
            Map<Integer, String> deptNames = new HashMap<>();
            for (Department d : v.getDepartments()) {
                deptNames.put(d.getId(), d.getName());
            }
            Map<Integer, PerfRating> rated = new HashMap<>();
            for (PerfRating r : ratings.listByCycle(c, cycle.getId())) {
                rated.put(r.getEmpNo(), r);
            }
            Map<Integer, Integer> confirmed = achievements.confirmedCountByEmp(c, cycle.getId());
            Map<Integer, StringBuilder> summaries = new HashMap<>();
            for (Achievement a : achievements.listConfirmedByCycle(c, cycle.getId())) {
                StringBuilder sb = summaries.computeIfAbsent(a.getEmpNo(), k -> new StringBuilder());
                if (sb.length() > 0) {
                    sb.append("；");
                }
                sb.append(a.getTitle());
            }
            boolean editable = cycle.getStatus() == CycleStatus.CALIBRATING;
            v.setEditable(editable);
            List<Bucket> buckets = new ArrayList<>();
            for (Employee e : employees.listActiveEntities(c, deptId)) {
                CalibrationRow row = new CalibrationRow();
                row.setEmpNo(e.getEmpNo());
                row.setName(e.getName());
                row.setDeptName(deptNames.get(e.getDeptId()));
                row.setLevelCode(e.getLevelCode());
                int cnt = confirmed.getOrDefault(e.getEmpNo(), 0);
                row.setConfirmedCount(cnt);
                StringBuilder sb = summaries.get(e.getEmpNo());
                if (sb != null) {
                    String s = sb.toString();
                    row.setAchievementSummary(s.length() > SUMMARY_MAX ? s.substring(0, SUMMARY_MAX) + "…" : s);
                }
                PerfRating r = rated.get(e.getEmpNo());
                if (r != null && gc.containsKey(r.getGrade())) {
                    GradeConfig g = gc.get(r.getGrade());
                    row.setGrade(g.getGrade());
                    row.setGradeLabel(g.getLabel());
                    row.setBucket(g.getBucket());
                    row.setCalibNote(r.getCalibNote());
                    buckets.add(g.getBucket());
                }
                if (e.getEmpNo() == mgr.getEmpNo()) {
                    row.setBlockReason("本人");
                } else if (cnt == 0) {
                    row.setBlockReason("无已确认业绩");
                } else if (!editable) {
                    row.setBlockReason(cycle.getStatus().getLabel());
                }
                row.setRateable(row.getBlockReason() == null);
                v.getRows().add(row);
            }
            v.setDistribution(DistributionCalculator.compute(buckets, target, tol));
            v.setEligibleUnrated(eligibleUnrated(c, cycle.getId()));
            v.setPendingCount(achievements.countPendingInCycle(c, cycle.getId()));
            v.setAchievementCount(achievementCount(c, cycle.getId()));
            v.setPageJson(JsonUtil.toJson(pageData(v, target, tol)));
            return v;
        });
    }

    private static PerfCycle pickDefault(List<PerfCycle> all) {
        for (CycleStatus s : new CycleStatus[]{CycleStatus.CALIBRATING, CycleStatus.OPEN, CycleStatus.CLOSED}) {
            for (PerfCycle p : all) {
                if (p.getStatus() == s) {
                    return p;
                }
            }
        }
        return null;
    }

    /** 内嵌到校准页的 JSON：前端据此在下拉框变化时重算分布、标红并切换“校准说明”是否必填。 */
    private static Map<String, Object> pageData(CalibrationView v, Map<Bucket, BigDecimal> target, BigDecimal tol) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cycleId", v.getCycle() == null ? null : v.getCycle().getId());
        m.put("status", v.getCycle() == null ? null : v.getCycle().getStatus());
        m.put("editable", v.isEditable());
        Map<String, Object> t = new LinkedHashMap<>();
        for (Bucket b : Bucket.values()) {
            t.put(b.name(), target.get(b));
        }
        m.put("target", t);
        m.put("tolerance", tol);
        List<Map<String, Object>> gs = new ArrayList<>();
        for (GradeConfig g : v.getGrades()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("grade", g.getGrade());
            x.put("bucket", g.getBucket());
            x.put("label", g.getLabel());
            x.put("score", g.getScore());
            gs.add(x);
        }
        m.put("grades", gs);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CalibrationRow r : v.getRows()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("empNo", r.getEmpNo());
            x.put("grade", r.getGrade());
            x.put("rateable", r.isRateable());
            rows.add(x);
        }
        m.put("rows", rows);
        return m;
    }

    /**
     * 定档：周期须为 CALIBRATING；员工在职、非本人、本周期至少 1 条已确认业绩。
     * 合并本次提交后重算范围内的分布，任一档偏离超过容忍度时必须填写校准说明。
     */
    public int rate(RateCmd cmd, LoginUser mgr) {
        requireManager(mgr);
        if (cmd.getItems() == null || cmd.getItems().isEmpty()) {
            throw new BizException("没有需要保存的定档");
        }
        String note = cmd.getNote() == null || cmd.getNote().isBlank() ? null : cmd.getNote().strip();
        Checks.maxLen(note, 300, "校准说明");
        Map<Bucket, BigDecimal> target = config.targetDistribution();
        BigDecimal tol = config.tolerance();
        return Db.tx(c -> {
            PerfCycle p = cycles.lock(c, cmd.getCycleId()).orElseThrow(() -> new NotFoundException("周期不存在"));
            if (p.getStatus() != CycleStatus.CALIBRATING) {
                throw new BizException("周期不在校准中，不能定档");
            }
            Map<String, GradeConfig> gc = new HashMap<>();
            for (GradeConfig g : grades.findAll(c)) {
                gc.put(g.getGrade(), g);
            }
            Map<Integer, String> existing = new HashMap<>();
            for (PerfRating r : ratings.listByCycle(c, p.getId())) {
                existing.put(r.getEmpNo(), r.getGrade());
            }
            Map<Integer, String> changes = new LinkedHashMap<>();
            for (RatingItem it : cmd.getItems()) {
                if (!gc.containsKey(it.getGrade())) {
                    throw new BizException("绩效等级不正确：" + it.getGrade());
                }
                if (it.getGrade().equals(existing.get(it.getEmpNo()))) {
                    continue; // 没有变化的行不重写，避免覆盖原有的校准说明
                }
                if (it.getEmpNo() == mgr.getEmpNo()) {
                    throw new BizException("不能给自己定档");
                }
                Employee e = employees.findActive(c, it.getEmpNo())
                        .orElseThrow(() -> new BizException("员工 " + it.getEmpNo() + " 不存在或已离职"));
                if (achievements.countConfirmed(c, e.getEmpNo(), p.getId()) == 0) {
                    throw new BizException(e.getName() + "（" + e.getEmpNo() + "）本周期没有已确认业绩，不能定档");
                }
                changes.put(e.getEmpNo(), it.getGrade());
            }
            if (changes.isEmpty()) {
                throw new BizException("没有任何变化");
            }
            Map<Integer, String> merged = new HashMap<>(existing);
            merged.putAll(changes);
            List<Bucket> scope = new ArrayList<>();
            for (Employee e : employees.listActiveEntities(c, cmd.getScopeDeptId())) {
                String g = merged.get(e.getEmpNo());
                if (g != null) {
                    scope.add(gc.get(g).getBucket());
                }
            }
            Distribution d = DistributionCalculator.compute(scope, target, tol);
            if (d.isAnyFlagged() && note == null) {
                throw new BizException("分布偏离目标超过 " + tol.movePointRight(2).stripTrailingZeros().toPlainString()
                        + " 个百分点，请填写校准说明");
            }
            for (Map.Entry<Integer, String> en : changes.entrySet()) {
                ratings.upsert(c, p.getId(), en.getKey(), en.getValue(), note, mgr.getEmpNo());
            }
            return changes.size();
        });
    }

    /**
     * 生成奖金草稿：周期须为 CLOSED；对每条系数 &gt; 0 的评级，金额 = 当前月薪 × 基准月数 × 系数。
     * 唯一键 (emp_no, type, source_cycle_id) 保证重复点击不会重复生成。
     */
    public int generateBonusDrafts(int cycleId, LoginUser mgr) {
        requireManager(mgr);
        BigDecimal baseMonths = config.bonusBaseMonths();
        return Db.tx(c -> {
            PerfCycle p = cycles.lock(c, cycleId).orElseThrow(() -> new NotFoundException("周期不存在"));
            if (p.getStatus() != CycleStatus.CLOSED) {
                throw new BizException("周期关闭后才能生成奖金草稿");
            }
            Map<String, GradeConfig> gc = new HashMap<>();
            for (GradeConfig g : grades.findAll(c)) {
                gc.put(g.getGrade(), g);
            }
            int created = 0;
            for (PerfRating r : ratings.listByCycle(c, cycleId)) {
                GradeConfig g = gc.get(r.getGrade());
                if (g == null || g.getBonusCoef().signum() <= 0) {
                    continue;
                }
                if (employees.findActive(c, r.getEmpNo()).isEmpty()) {
                    continue;
                }
                Optional<Salary> s = salaries.find(c, r.getEmpNo());
                if (s.isEmpty()) {
                    continue;
                }
                BigDecimal amount = Money.of(s.get().getBaseMonthly().multiply(baseMonths).multiply(g.getBonusCoef()));
                created += rewards.insertDraftIgnore(c, r.getEmpNo(), amount, cycleId,
                        p.getName() + " 绩效奖金（" + g.getGrade() + " · 系数 " + g.getBonusCoef().toPlainString() + "）",
                        mgr.getEmpNo());
            }
            return created;
        });
    }

    private static void requireManager(LoginUser u) {
        if (u == null || !u.isManager()) {
            throw new ForbiddenException();
        }
    }
}
