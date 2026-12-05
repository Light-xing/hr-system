package com.hr.service;

import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.UserAccountDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.LoginUser;
import com.hr.model.entity.Department;
import com.hr.model.entity.Employee;
import com.hr.model.entity.UserAccount;
import com.hr.util.PasswordUtil;
import java.util.Optional;

/** 登录、修改密码、账号有效性复核（AuthFilter 每次请求调用）。 */
public class AuthService {
    private final UserAccountDao accounts;
    private final EmployeeDao employees;
    private final DepartmentDao departments;

    public AuthService(UserAccountDao accounts, EmployeeDao employees, DepartmentDao departments) {
        this.accounts = accounts;
        this.employees = employees;
        this.departments = departments;
    }

    /**
     * 先校验口令，再判断账号状态：没有口令的人无法借提示语探测某个账号是否存在或已离职。
     */
    public LoginUser login(String username, String password) {
        if (username == null || password == null) {
            throw new BizException("用户名或密码错误");
        }
        return Db.read(c -> {
            Optional<UserAccount> found = accounts.findByUsername(c, username);
            String hash = found.map(UserAccount::getPasswordHash).orElse(null);
            if (!PasswordUtil.check(password, hash)) {
                throw new BizException("用户名或密码错误");
            }
            UserAccount a = found.get();
            Employee e = employees.findByEmpNo(c, a.getEmpNo())
                    .orElseThrow(() -> new BizException("用户名或密码错误"));
            if (!a.isEnabled() || !e.isActive()) {
                throw new BizException("账号已失效");
            }
            accounts.touchLogin(c, a.getId());
            LoginUser u = new LoginUser();
            u.setAccountId(a.getId());
            u.setEmpNo(e.getEmpNo());
            u.setUsername(a.getUsername());
            u.setName(e.getName());
            u.setRole(a.getRole());
            u.setDeptId(e.getDeptId());
            u.setDeptName(departments.findById(c, e.getDeptId()).map(Department::getName).orElse(""));
            u.setMustChangePwd(a.isMustChangePwd());
            return u;
        });
    }

    /** 修改密码：校验旧口令与新口令强度，成功后清除“需改密”标记并同步 session 中的身份。 */
    public void changePassword(LoginUser me, String oldPwd, String newPwd, String confirmPwd) {
        if (newPwd == null || !newPwd.equals(confirmPwd)) {
            throw new BizException("两次输入的新密码不一致");
        }
        Db.tx(c -> {
            UserAccount a = accounts.findById(c, me.getAccountId()).orElseThrow(NotFoundException::new);
            if (!PasswordUtil.check(oldPwd, a.getPasswordHash())) {
                throw new BizException("原密码不正确");
            }
            PasswordUtil.validateNew(oldPwd, newPwd);
            accounts.updatePassword(c, a.getId(), PasswordUtil.hash(newPwd), false);
            return null;
        });
        me.setMustChangePwd(false);
    }

    /** 账号启用且员工在职（每次请求复核，离职办理后下一次请求即失效）。 */
    public boolean isActive(int accountId) {
        return Db.read(c -> accounts.isActive(c, accountId));
    }
}
