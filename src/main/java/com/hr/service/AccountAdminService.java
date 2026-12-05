package com.hr.service;

import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.JobLevelDao;
import com.hr.dao.SalaryChangeDao;
import com.hr.dao.SalaryDao;
import com.hr.dao.UserAccountDao;
import com.hr.dao.support.DataAccessException;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.CreateUserCmd;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.view.UserRow;
import com.hr.model.entity.Department;
import com.hr.model.entity.Employee;
import com.hr.model.entity.JobLevel;
import com.hr.model.entity.Salary;
import com.hr.model.entity.SalaryChange;
import com.hr.model.entity.UserAccount;
import com.hr.model.enums.ChangeType;
import com.hr.model.enums.Role;
import com.hr.util.Checks;
import com.hr.util.Money;
import com.hr.util.PasswordUtil;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/** 一般用户（HR）的账号管理：用户列表、新建用户（一个事务写 4 张表）、重置密码。 */
public class AccountAdminService {
    private static final BigDecimal MIN_MONTHS = new BigDecimal("12");
    private static final BigDecimal MAX_MONTHS = new BigDecimal("18");
    private static final BigDecimal MAX_ALLOWANCE = new BigDecimal("1000000");

    private final EmployeeDao employees;
    private final UserAccountDao accounts;
    private final SalaryDao salaries;
    private final SalaryChangeDao changes;
    private final JobLevelDao levels;
    private final DepartmentDao departments;

    public AccountAdminService(EmployeeDao employees, UserAccountDao accounts, SalaryDao salaries,
                               SalaryChangeDao changes, JobLevelDao levels, DepartmentDao departments) {
        this.employees = employees;
        this.accounts = accounts;
        this.salaries = salaries;
        this.changes = changes;
        this.levels = levels;
        this.departments = departments;
    }

    /** 新建或重置后只显示一次的临时口令（放进 session 后立即被页面取走）。 */
    public static class IssuedPassword implements Serializable {
        private static final long serialVersionUID = 1L;
        private final int empNo;
        private final String name;
        private final String username;
        private final String tempPassword;
        private final boolean created;

        public IssuedPassword(int empNo, String name, String username, String tempPassword, boolean created) {
            this.empNo = empNo;
            this.name = name;
            this.username = username;
            this.tempPassword = tempPassword;
            this.created = created;
        }

        public int getEmpNo() {
            return empNo;
        }

        public String getName() {
            return name;
        }

        public String getUsername() {
            return username;
        }

        public String getTempPassword() {
            return tempPassword;
        }

        public boolean isCreated() {
            return created;
        }
    }

    public List<UserRow> listActive(Integer deptId, String keyword) {
        return Db.read(c -> accounts.listActive(c, deptId, keyword));
    }

    public List<Department> departments() {
        return Db.read(departments::findAll);
    }

    public List<JobLevel> levels() {
        return Db.read(levels::findAll);
    }

    /** 新建用户：员工、账号、薪资、入职定薪快照在同一个事务里写入。 */
    public IssuedPassword createUser(CreateUserCmd cmd, LoginUser hr) {
        requireHr(hr);
        String name = Checks.required(cmd.getName(), "姓名");
        Checks.maxLen(name, 30, "姓名");
        String position = Checks.required(cmd.getPosition(), "岗位");
        Checks.maxLen(position, 50, "岗位");
        String username = Checks.required(cmd.getUsername(), "用户名").toLowerCase();
        Checks.username(username);
        if (cmd.getRole() != Role.EMPLOYEE && cmd.getRole() != Role.HR) {
            throw new BizException("只能新建员工或 HR 账号");
        }
        LocalDate hire = cmd.getHireDate();
        if (hire == null) {
            throw new BizException("请填写入职日期");
        }
        if (hire.isAfter(LocalDate.now())) {
            throw new BizException("入职日期不能晚于今天");
        }
        BigDecimal allowance = Money.of(cmd.getAllowance() == null ? BigDecimal.ZERO : cmd.getAllowance());
        if (allowance.signum() < 0) {
            throw new BizException("补贴不能为负数");
        }
        if (allowance.compareTo(MAX_ALLOWANCE) >= 0) {
            throw new BizException("补贴须在 0～1,000,000 之间");
        }
        // 先按 0.1 取整再校验：库里的 N 薪是 DECIMAL(3,1)，13.25 这类输入不能直接 setScale(1)（会抛 ArithmeticException）
        BigDecimal months = (cmd.getMonthsPerYear() == null ? new BigDecimal("13.0") : cmd.getMonthsPerYear())
                .setScale(1, RoundingMode.HALF_UP);
        if (months.compareTo(MIN_MONTHS) < 0 || months.compareTo(MAX_MONTHS) > 0) {
            throw new BizException("N 薪须在 12～18 之间");
        }
        if (cmd.getBaseMonthly() == null) {
            throw new BizException("请填写初始月薪");
        }
        BigDecimal base = Money.of(cmd.getBaseMonthly());
        String temp = PasswordUtil.tempPassword();
        String hash = PasswordUtil.hash(temp);

        try {
            int empNo = Db.tx(c -> {
                departments.findById(c, cmd.getDeptId()).orElseThrow(() -> new BizException("部门不存在"));
                JobLevel level = levels.find(c, cmd.getLevelCode()).orElseThrow(() -> new BizException("职级不存在"));
                if (!level.contains(base)) {
                    throw new BizException("初始月薪须在 " + level.getCode() + " 带宽 " + level.getSalaryMin().toPlainString()
                            + "～" + level.getSalaryMax().toPlainString() + " 之内");
                }
                if (accounts.existsUsername(c, username)) {
                    throw new BizException("用户名已存在");
                }
                Employee e = new Employee();
                e.setName(name);
                e.setDeptId(cmd.getDeptId());
                e.setPosition(position);
                e.setLevelCode(level.getCode());
                e.setHireDate(hire);
                int no = employees.insert(c, e);

                UserAccount a = new UserAccount();
                a.setEmpNo(no);
                a.setUsername(username);
                a.setPasswordHash(hash);
                a.setRole(cmd.getRole());
                a.setEnabled(true);
                a.setMustChangePwd(true);
                accounts.insert(c, a);

                Salary s = new Salary();
                s.setEmpNo(no);
                s.setBaseMonthly(base);
                s.setAllowance(allowance);
                s.setMonthsPerYear(months);
                salaries.insert(c, s);

                SalaryChange sc = new SalaryChange();
                sc.setEmpNo(no);
                sc.setChangeType(ChangeType.ONBOARD);
                sc.setNewBase(base);
                sc.setNewLevel(level.getCode());
                sc.setNewAllowance(allowance);
                sc.setNewMonths(months);
                sc.setReason("入职定薪");
                sc.setOperatorEmpNo(hr.getEmpNo());
                sc.setEffectiveDate(hire);
                changes.insert(c, sc);
                return no;
            });
            return new IssuedPassword(empNo, name, username, temp, true);
        } catch (DataAccessException e) {
            if (e.getErrorCode() == 1062) {
                throw new BizException("用户名已存在");
            }
            throw e;
        }
    }

    /** 重置密码：目标须在职、不是本人、不是管理者账号；之后首次登录须改密。 */
    public IssuedPassword resetPassword(int empNo, LoginUser hr) {
        requireHr(hr);
        if (empNo == hr.getEmpNo()) {
            throw new BizException("不能重置自己的密码，请使用“修改密码”");
        }
        String temp = PasswordUtil.tempPassword();
        String hash = PasswordUtil.hash(temp);
        return Db.tx(c -> {
            Employee e = employees.findActive(c, empNo).orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            UserAccount a = accounts.findByEmpNo(c, empNo).orElseThrow(NotFoundException::new);
            if (a.getRole() == Role.MANAGER) {
                throw new ForbiddenException("不能重置管理者账号的密码");
            }
            accounts.updatePassword(c, a.getId(), hash, true);
            return new IssuedPassword(empNo, e.getName(), a.getUsername(), temp, false);
        });
    }

    private static void requireHr(LoginUser u) {
        if (u == null || !u.isHr()) {
            throw new ForbiddenException();
        }
    }
}
