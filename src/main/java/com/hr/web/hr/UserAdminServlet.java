package com.hr.web.hr;

import com.hr.exception.BizException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.CreateUserCmd;
import com.hr.model.enums.Role;
import com.hr.service.AccountAdminService.IssuedPassword;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * /hr/users：HR 的在职用户管理（R2）。列表、新建用户、只读档案、重置密码。
 * 页面不显示任何薪资字段；新建用户表单是 HR 唯一可以录入月薪的入口。
 */
@WebServlet({"/hr/users", "/hr/users/*"})
public class UserAdminServlet extends BaseServlet {

    @Override
    /** GET 分派：/ 用户列表、/new 新建表单、/view 只读档案。 */
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (subPath(req)) {
            case "/" -> list(req, resp);
            case "/new" -> newForm(req, resp);
            case "/view" -> view(req, resp);
            default -> throw new NotFoundException();
        }
    }

    @Override
    /** POST 分派：/new 新建用户、/reset 重置密码。 */
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (subPath(req)) {
            case "/new" -> create(req, resp);
            case "/reset" -> reset(req, resp);
            default -> throw new NotFoundException();
        }
    }

    /** 用户列表：筛选在职员工，并一次性读取新建/重置后产生的临时口令。 */
    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer deptId = Params.filterInt(req, "deptId");
        String keyword = Params.str(req, "keyword");
        req.setAttribute("rows", app().accounts.listActive(deptId, keyword));
        req.setAttribute("departments", app().accounts.departments());
        req.setAttribute("deptId", deptId);
        req.setAttribute("keyword", keyword);
        HttpSession session = req.getSession(false);
        Object issued = session == null ? null : session.getAttribute("issuedPassword");
        if (issued instanceof IssuedPassword password) {
            req.setAttribute("issued", password);
            session.removeAttribute("issuedPassword");
        }
        render(req, resp, "hr/users");
    }

    /** 新建用户表单：部门、职级、可分配角色和今天的日期。 */
    private void newForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        loadNewForm(req);
        render(req, resp, "hr/user-new");
    }

    /** 只读档案：不含薪资，也不提供任何编辑入口。 */
    private void view(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int empNo = Params.requiredInt(req, "empNo", "工号");
        req.setAttribute("view", app().profile.getReadonly(empNo));
        render(req, resp, "hr/user-view");
    }

    /** 新建用户：成功后把临时口令放进 session，仅列表页显示一次。 */
    private void create(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        CreateUserCmd cmd = new CreateUserCmd();
        try {
            cmd.setName(Params.requiredText(req, "name", "姓名", 30));
            cmd.setDeptId(Params.requiredInt(req, "deptId", "部门"));
            cmd.setPosition(Params.requiredText(req, "position", "岗位", 50));
            cmd.setLevelCode(Params.requiredText(req, "levelCode", "职级", 8));
            cmd.setHireDate(Params.date(req, "hireDate", "入职日期"));
            cmd.setRole(Params.enumOf(req, "role", Role.class, "角色"));
            cmd.setUsername(Params.requiredText(req, "username", "用户名", 30));
            cmd.setBaseMonthly(Params.decimal(req, "baseMonthly", "初始月薪"));
            cmd.setAllowance(Params.optionalDecimal(req, "allowance", "补贴"));
            cmd.setMonthsPerYear(Params.optionalDecimal(req, "monthsPerYear", "N 薪"));
            IssuedPassword issued = app().accounts.createUser(cmd, me(req));
            req.getSession().setAttribute("issuedPassword", issued);
            success(req, "已新建用户 " + issued.getName());
            redirect(req, resp, "/hr/users");
        } catch (BizException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("form", cmd);
            loadNewForm(req);
            render(req, resp, "hr/user-new");
        }
    }

    /** 重置密码：目标校验由 Service 完成，临时口令同样只显示一次。 */
    private void reset(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int empNo = Params.requiredInt(req, "empNo", "工号");
        IssuedPassword issued = app().accounts.resetPassword(empNo, me(req));
        req.getSession().setAttribute("issuedPassword", issued);
        success(req, "已重置 " + issued.getName() + " 的密码");
        redirect(req, resp, "/hr/users");
    }

    /** 新建表单需要的只读选项；回填时重新设置，保证页面完整。 */
    private void loadNewForm(HttpServletRequest req) {
        req.setAttribute("departments", app().accounts.departments());
        req.setAttribute("levels", app().accounts.levels());
        req.setAttribute("roles", List.of(Role.EMPLOYEE, Role.HR));
        req.setAttribute("today", LocalDate.now());
    }
}
