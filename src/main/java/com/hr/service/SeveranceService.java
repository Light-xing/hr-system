package com.hr.service;

import com.hr.dao.EmployeeDao;
import com.hr.dao.ResignationDao;
import com.hr.dao.SalaryChangeDao;
import com.hr.dao.SpecialRewardDao;
import com.hr.dao.UserAccountDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.OffboardCmd;
import com.hr.model.dto.calc.MonthlyPay;
import com.hr.model.dto.calc.SeveranceInput;
import com.hr.model.dto.calc.SeveranceResult;
import com.hr.model.dto.view.EmployeeRow;
import com.hr.model.dto.view.ResignedRow;
import com.hr.model.dto.view.ResignedView;
import com.hr.model.dto.view.UserRow;
import com.hr.model.entity.Employee;
import com.hr.model.entity.Resignation;
import com.hr.model.entity.SalaryChange;
import com.hr.model.enums.Rehire;
import com.hr.model.enums.Role;
import com.hr.model.enums.ResignType;
import com.hr.service.rule.PayHistory;
import com.hr.service.rule.SeveranceCalculator;
import com.hr.util.Checks;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 离职办理（R4 + F5）：预览补偿 → 确认办理（一个事务：写离职记录、员工标记离职、停用账号、作废奖金草稿）。
 * 办理即生效，所以最后工作日不晚于今天；提交时服务端重新计算补偿，不采用前端金额。
 */
public class SeveranceService {
    private final EmployeeDao employees;
    private final UserAccountDao accounts;
    private final SalaryChangeDao changes;
    private final SpecialRewardDao rewards;
    private final ResignationDao resignations;
    private final ProfileService profiles;
    private final ConfigService config;

    public SeveranceService(EmployeeDao employees, UserAccountDao accounts, SalaryChangeDao changes,
                            SpecialRewardDao rewards, ResignationDao resignations, ProfileService profiles,
                            ConfigService config) {
        this.employees = employees;
        this.accounts = accounts;
        this.changes = changes;
        this.rewards = rewards;
        this.resignations = resignations;
        this.profiles = profiles;
        this.config = config;
    }

    /** 可办理离职的在职员工（排除本人与管理者：管理者的离职不由 HR 办理）。 */
    public List<EmployeeRow> candidates(LoginUser hr) {
        requireHr(hr);
        return Db.read(c -> {
            Set<Integer> managers = accounts.listActive(c, null, null).stream()
                    .filter(u -> u.getRole() == Role.MANAGER).map(UserRow::getEmpNo).collect(Collectors.toSet());
            return employees.listActive(c, null, null).stream()
                    .filter(r -> r.getEmpNo() != hr.getEmpNo() && !managers.contains(r.getEmpNo()))
                    .collect(Collectors.toList());
        });
    }

    public SeveranceResult preview(OffboardCmd cmd, LoginUser hr) {
        requireHr(hr);
        validate(cmd, hr);
        return Db.read(c -> {
            Employee e = employees.findActive(c, cmd.getEmpNo())
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            requireNotManager(c, e.getEmpNo());
            return compute(c, e, cmd);
        });
    }

    /** HR 不能为管理者办理离职，也不应借预览看到管理者的补偿基数（与“HR 不能新建 / 重置管理者账号”同口径）。 */
    private void requireNotManager(Connection c, int empNo) throws SQLException {
        if (accounts.findByEmpNo(c, empNo).map(a -> a.getRole() == Role.MANAGER).orElse(false)) {
            throw new ForbiddenException("不能为管理者办理离职");
        }
    }

    /** 确认办理，返回离职记录 id（供完成页下载离职证明）。 */
    public int offboard(OffboardCmd cmd, LoginUser hr) {
        requireHr(hr);
        validate(cmd, hr);
        if (!cmd.isConfirmed()) {
            throw new BizException("请先预览补偿明细，并勾选“已核对”");
        }
        return Db.tx(c -> {
            Employee e = employees.lockActive(c, cmd.getEmpNo())
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            requireNotManager(c, e.getEmpNo());
            SeveranceResult r = compute(c, e, cmd);
            Resignation res = new Resignation();
            res.setEmpNo(e.getEmpNo());
            res.setType(cmd.getType());
            res.setLastDay(cmd.getLastDay());
            res.setReason(cmd.getReason());
            res.setRehire(cmd.getRehire() == null ? Rehire.TBD : cmd.getRehire());
            res.setServiceN(r.getServiceN());
            res.setAvgMonthly(r.getAvgMonthly());
            res.setBaseUsed(r.getBaseUsed());
            res.setCapped(r.isCapped());
            res.setMultiplier(r.getMultiplier());
            res.setNoticePay(r.getNoticePay());
            res.setCompensation(r.getCompensation());
            res.setHandledBy(hr.getEmpNo());
            int id = resignations.insert(c, res);
            if (employees.markResigned(c, e.getEmpNo()) != 1) {
                throw new BizException("员工状态已变化，请刷新");
            }
            accounts.disableByEmpNo(c, e.getEmpNo());
            rewards.cancelDraftsOf(c, e.getEmpNo());
            return id;
        });
    }

    private static void validate(OffboardCmd cmd, LoginUser hr) {
        if (cmd.getEmpNo() == hr.getEmpNo()) {
            throw new BizException("不能为自己办理离职");
        }
        if (cmd.getType() == null) {
            throw new BizException("请选择离职类型");
        }
        if (cmd.getLastDay() == null) {
            throw new BizException("请填写最后工作日");
        }
        if (cmd.getLastDay().isAfter(LocalDate.now())) {
            throw new BizException("最后工作日不能晚于今天（办理即生效）");
        }
        if (cmd.getReason() != null) {
            cmd.setReason(cmd.getReason().isBlank() ? null : cmd.getReason().strip());
        }
        Checks.maxLen(cmd.getReason(), 300, "离职原因");
    }

    /** 补偿计算：平均工资取离职前 k 个月（月末生效的月薪 + 补贴）与窗口内已发放的现金和绩效奖金。 */
    private SeveranceResult compute(Connection c, Employee e, OffboardCmd cmd) throws SQLException {
        LocalDate last = cmd.getLastDay();
        if (last.isBefore(e.getHireDate())) {
            throw new BizException("最后工作日不能早于入职日期（" + e.getHireDate() + "）");
        }
        PayHistory h = PayHistory.of(changes.listByEmp(c, e.getEmpNo()));
        SalaryChange st = h.stateAt(last).orElseThrow(() -> new BizException("没有薪资记录，无法计算补偿"));
        int k = SeveranceCalculator.windowMonths(e.getHireDate(), last);
        YearMonth end = YearMonth.from(last);
        YearMonth begin = end.minusMonths(k - 1L);
        BigDecimal sum = BigDecimal.ZERO;
        for (MonthlyPay p : h.monthly(begin, end)) {
            sum = sum.add(p.getTotal());
        }
        BigDecimal bonus = rewards.sumGrantedCashBetween(c, e.getEmpNo(), begin.atDay(1), last);
        BigDecimal avg = Money.div(sum.add(bonus), BigDecimal.valueOf(k));
        BigDecimal lastMonth = st.getNewBase().add(st.getNewAllowance());
        return SeveranceCalculator.calculate(new SeveranceInput(e.getHireDate(), last, cmd.getType(), avg, k,
                lastMonth, config.socialAvgWage()));
    }

    /**
     * 办理完成页用的摘要：只允许经办 HR 读取本次办理的记录（id 由调用方从 session 取得，不接受请求参数）。
     */
    public ResignedRow handledSummary(int resignationId, LoginUser hr) {
        requireHr(hr);
        return Db.read(c -> {
            Resignation r = resignations.findById(c, resignationId)
                    .orElseThrow(() -> new NotFoundException("离职记录不存在"));
            if (r.getHandledBy() != hr.getEmpNo()) {
                throw new ForbiddenException();
            }
            Employee e = employees.findByEmpNo(c, r.getEmpNo()).orElseThrow(NotFoundException::new);
            ResignedRow row = new ResignedRow();
            row.setId(r.getId());
            row.setEmpNo(e.getEmpNo());
            row.setName(e.getName());
            row.setPosition(e.getPosition());
            row.setHireDate(e.getHireDate());
            row.setLastDay(r.getLastDay());
            row.setType(r.getType());
            row.setRehire(r.getRehire());
            row.setCompensation(r.getCompensation());
            row.setCreatedAt(r.getCreatedAt());
            row.setCertNo(r.getCertNo());
            return row;
        });
    }

    /** 离职员工库（仅管理者）。 */
    public List<ResignedRow> listResigned(ResignType type, Rehire rehire, LoginUser mgr) {
        requireManager(mgr);
        return Db.read(c -> resignations.list(c, type, rehire));
    }

    /** 离职员工档案与补偿明细（仅管理者）。 */
    public ResignedView resignedDetail(int empNo, LoginUser mgr) {
        requireManager(mgr);
        return Db.read(c -> {
            Resignation r = resignations.findByEmpNo(c, empNo)
                    .orElseThrow(() -> new NotFoundException("没有该员工的离职记录"));
            Employee e = employees.findByEmpNo(c, empNo).orElseThrow(NotFoundException::new);
            ResignedView v = new ResignedView();
            v.setResignation(r);
            v.setProfile(profiles.viewOf(c, e));
            v.setHandledByName(employees.namesOf(c, List.of(r.getHandledBy())).getOrDefault(r.getHandledBy(), ""));
            DecimalFormat f = new DecimalFormat("#,##0.00");
            v.getSteps().add("工龄 N = " + r.getServiceN().stripTrailingZeros().toPlainString()
                    + (r.isCapped() ? "（高薪封顶，N 最多 12）" : ""));
            v.getSteps().add("平均月工资 ¥" + f.format(r.getAvgMonthly()) + "，计算基数 ¥" + f.format(r.getBaseUsed())
                    + (r.isCapped() ? "（按 3 倍社平封顶）" : ""));
            v.getSteps().add(r.getType().getLabel() + "（" + r.getType().getBasis() + "）：倍数 " + r.getMultiplier());
            if (r.getNoticePay().signum() > 0) {
                v.getSteps().add("代通知金 ¥" + f.format(r.getNoticePay()));
            }
            v.getSteps().add("合计 ¥" + f.format(r.getCompensation()));
            return v;
        });
    }

    private static void requireHr(LoginUser u) {
        if (u == null || !u.isHr()) {
            throw new ForbiddenException();
        }
    }

    private static void requireManager(LoginUser u) {
        if (u == null || !u.isManager()) {
            throw new ForbiddenException();
        }
    }
}
