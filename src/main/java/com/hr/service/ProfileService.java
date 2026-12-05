package com.hr.service;

import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.JobLevelDao;
import com.hr.dao.WorkHistoryDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.ProfileForm;
import com.hr.model.dto.view.EmployeeRow;
import com.hr.model.dto.view.ProfileView;
import com.hr.model.entity.Department;
import com.hr.model.entity.Employee;
import com.hr.model.entity.WorkHistory;
import com.hr.util.Checks;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

/**
 * 个人信息与锁定（R1 R2 R3）：empNo 一律由调用方从 session 取得。
 * 锁定字段首次提交后只读；之后的保存只更新可维护字段（SQL 里根本不出现锁定列）。
 */
public class ProfileService {
    private final EmployeeDao employees;
    private final WorkHistoryDao histories;
    private final DepartmentDao departments;
    private final JobLevelDao levels;

    public ProfileService(EmployeeDao employees, WorkHistoryDao histories, DepartmentDao departments,
                          JobLevelDao levels) {
        this.employees = employees;
        this.histories = histories;
        this.departments = departments;
        this.levels = levels;
    }

    /** 本人档案（在职）。 */
    public Employee get(int empNo) {
        return Db.read(c -> employees.findActive(c, empNo))
                .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
    }

    /** 只读档案（HR、管理者查看在职员工）：基本信息 + 部门 + 职级 + 就职经历，不含薪资。 */
    public ProfileView getReadonly(int empNo) {
        return Db.read(c -> {
            Employee e = employees.findActive(c, empNo)
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            return viewOf(c, e);
        });
    }

    /** 组装只读档案；离职库也复用它（调用方负责权限）。 */
    public ProfileView viewOf(Connection c, Employee e) throws SQLException {
        ProfileView v = new ProfileView();
        v.setEmployee(e);
        v.setDeptName(departments.findById(c, e.getDeptId()).map(Department::getName).orElse(""));
        v.setLevel(levels.find(c, e.getLevelCode()).orElse(null));
        v.setHistory(histories.listByEmp(c, e.getEmpNo()));
        return v;
    }

    /**
     * 保存个人信息。未锁定时：校验锁定字段后整体写入并锁定（带 info_locked = 0 条件，防重复提交）；
     * 已锁定时：只更新可维护字段，客户端多传的锁定字段被忽略。
     *
     * @return true 表示本次提交完成了锁定
     */
    public boolean save(int empNo, ProfileForm f) {
        validateMutable(f);
        return Db.tx(c -> {
            Employee emp = employees.lockActive(c, empNo)
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            if (!emp.isInfoLocked()) {
                validateLocked(f);
                if (employees.updateAllAndLock(c, empNo, f) == 0) {
                    throw new BizException("资料已锁定，请刷新页面");
                }
                return true;
            }
            employees.updateMutable(c, empNo, f);
            return false;
        });
    }

    private static void validateMutable(ProfileForm f) {
        Checks.maxLen(f.getPhone(), 20, "手机");
        Checks.phone(f.getPhone(), "手机");
        Checks.maxLen(f.getEmail(), 100, "邮箱");
        Checks.email(f.getEmail());
        Checks.maxLen(f.getAddress(), 200, "住址");
        Checks.maxLen(f.getEmergencyContact(), 30, "紧急联系人");
        Checks.maxLen(f.getEmergencyPhone(), 20, "紧急联系电话");
        Checks.phone(f.getEmergencyPhone(), "紧急联系电话");
        Checks.maxLen(f.getSelfIntro(), 1000, "自我介绍");
    }

    private static void validateLocked(ProfileForm f) {
        f.setName(Checks.required(f.getName(), "姓名"));
        Checks.maxLen(f.getName(), 30, "姓名");
        if (f.getGender() == null) {
            throw new BizException("请选择性别");
        }
        if (f.getBirthDate() == null) {
            throw new BizException("请填写出生日期");
        }
        int age = Period.between(f.getBirthDate(), LocalDate.now()).getYears();
        if (f.getBirthDate().isAfter(LocalDate.now()) || age < 16 || age > 70) {
            throw new BizException("出生日期不合理（年龄须在 16～70 岁之间）");
        }
        f.setNativePlace(Checks.required(f.getNativePlace(), "籍贯"));
        Checks.maxLen(f.getNativePlace(), 50, "籍贯");
        if (f.getEducation() == null) {
            throw new BizException("请选择最高学历");
        }
        f.setSchool(Checks.required(f.getSchool(), "毕业院校"));
        Checks.maxLen(f.getSchool(), 60, "毕业院校");
        f.setMajor(Checks.required(f.getMajor(), "专业"));
        Checks.maxLen(f.getMajor(), 60, "专业");
    }

    public List<WorkHistory> listHistory(int empNo) {
        return Db.read(c -> histories.listByEmp(c, empNo));
    }

    /** 追加一条曾经就职经历（只增不改）：开始早于结束，结束不晚于本公司入职日期。 */
    public void addHistory(int empNo, WorkHistory h) {
        h.setCompany(Checks.required(h.getCompany(), "公司名称"));
        Checks.maxLen(h.getCompany(), 100, "公司名称");
        h.setPosition(Checks.required(h.getPosition(), "职位"));
        Checks.maxLen(h.getPosition(), 50, "职位");
        Checks.maxLen(h.getDescription(), 500, "工作描述");
        if (h.getStartDate() == null || h.getEndDate() == null) {
            throw new BizException("请填写起止日期");
        }
        if (!h.getStartDate().isBefore(h.getEndDate())) {
            throw new BizException("开始日期须早于结束日期");
        }
        Db.tx(c -> {
            Employee e = employees.findActive(c, empNo)
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            if (h.getEndDate().isAfter(e.getHireDate())) {
                throw new BizException("结束日期不能晚于本公司入职日期（" + e.getHireDate() + "）");
            }
            h.setEmpNo(empNo);
            histories.insert(c, h);
            return null;
        });
    }

    public List<EmployeeRow> listActive(Integer deptId, String keyword) {
        return Db.read(c -> employees.listActive(c, deptId, keyword));
    }

    public List<Department> departments() {
        return Db.read(departments::findAll);
    }
}
