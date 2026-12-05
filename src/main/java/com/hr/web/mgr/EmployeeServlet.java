package com.hr.web.mgr;

import com.hr.exception.NotFoundException;
import com.hr.model.dto.LoginUser;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /mgr/employees：在职员工列表、只读档案与他人时间轴（R1 R6 F4）。仅管理者可访问，由 AuthFilter 把关。
 */
@WebServlet({"/mgr/employees", "/mgr/employees/*"})
public class EmployeeServlet extends BaseServlet {

    /** 列表、档案、时间轴按子路径分派，未知子路径返回 404。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = subPath(req);
        switch (path) {
            case "/" -> list(req, resp);
            case "/view" -> view(req, resp);
            case "/timeline" -> timeline(req, resp);
            default -> throw new NotFoundException();
        }
    }

    /** 在职员工列表：按部门和关键字筛选，并回显筛选条件。 */
    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer deptId = Params.filterInt(req, "deptId");
        String keyword = Params.str(req, "keyword");
        req.setAttribute("rows", app().profile.listActive(deptId, keyword));
        req.setAttribute("departments", app().profile.departments());
        req.setAttribute("deptId", deptId);
        req.setAttribute("keyword", keyword);
        render(req, resp, "mgr/employees");
    }

    /** 员工只读档案：档案、业绩、绩效、薪资、奖励五块数据。 */
    private void view(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        int empNo = Params.requiredInt(req, "empNo", "工号");
        req.setAttribute("view", app().profile.getReadonly(empNo));
        req.setAttribute("achievements", app().achievements.listMine(empNo));
        req.setAttribute("cycleNames", app().achievements.cycleNames());
        req.setAttribute("ratings", app().perf.ratingHistory(empNo, 8));
        req.setAttribute("pkg", app().packages.summary(empNo));
        req.setAttribute("salaryHistory", app().salary.history(empNo, me));
        req.setAttribute("rewards", app().rewards.history(empNo));
        req.setAttribute("self", empNo == me.getEmpNo());
        render(req, resp, "mgr/employee-view");
    }

    /** 管理者查看他人的成长时间轴（只读），复用本人时间轴页面。 */
    private void timeline(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int empNo = Params.requiredInt(req, "empNo", "工号");
        req.setAttribute("events", app().timeline.timeline(empNo));
        req.setAttribute("badges", app().timeline.badges(empNo));
        req.setAttribute("subject", app().timeline.subject(empNo));
        req.setAttribute("self", false);
        render(req, resp, "me/timeline");
    }
}
