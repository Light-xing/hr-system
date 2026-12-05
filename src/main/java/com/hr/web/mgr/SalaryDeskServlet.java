package com.hr.web.mgr;

import com.hr.exception.BizException;
import com.hr.model.dto.AdjustCmd;
import com.hr.model.dto.LoginUser;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /mgr/salary/adjust：调薪候选列表与调薪决策台（设计点 D + F1）。
 * 无 empNo 参数时列出候选；有 empNo 时打开该员工的决策台；POST 提交调薪，失败时回填草稿。
 */
@WebServlet("/mgr/salary/adjust")
public class SalaryDeskServlet extends BaseServlet {

    /** 无 empNo 时列出调薪候选（可按部门筛选），有 empNo 时打开该员工的调薪决策台。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer empNo = Params.filterInt(req, "empNo");
        if (empNo == null) {
            list(req, resp);
        } else {
            desk(req, resp, empNo);
        }
    }

    /** 调薪候选：轮次取最近一个已关闭的绩效周期，列表已按 CR 升序。 */
    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        Integer deptId = Params.filterInt(req, "deptId");
        req.setAttribute("rows", app().salary.candidates(me, deptId));
        req.setAttribute("departments", app().salary.departments());
        req.setAttribute("reviewCycle", app().salary.reviewCycle());
        req.setAttribute("deptId", deptId);
        render(req, resp, "mgr/salary-candidates");
    }

    /** 调薪决策台：一次性装配默认区、带宽、预算与折叠区数据。 */
    private void desk(HttpServletRequest req, HttpServletResponse resp, int empNo)
            throws ServletException, IOException {
        req.setAttribute("desk", app().salary.loadDesk(empNo, me(req)));
        render(req, resp, "mgr/salary-desk");
    }

    /** 提交调薪；业务校验失败时把错误、草稿和最新工作台数据回填到页面。 */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        AdjustCmd cmd = new AdjustCmd();
        try {
            cmd.setEmpNo(Params.requiredInt(req, "empNo", "工号"));
            cmd.setNewBase(Params.decimal(req, "newBase", "新月薪"));
            cmd.setNewLevel(Params.str(req, "newLevel"));
            cmd.setReason(Params.text(req, "reason", "调薪理由", 200));
            cmd.setExpectedVersion(Params.requiredInt(req, "version", "版本"));
            app().salary.adjust(cmd, me);
        } catch (BizException e) {
            if (cmd.getEmpNo() <= 0) {
                throw e;
            }
            req.setAttribute("error", e.getMessage());
            req.setAttribute("draft", cmd);
            req.setAttribute("desk", app().salary.loadDesk(cmd.getEmpNo(), me));
            render(req, resp, "mgr/salary-desk");
            return;
        }
        success(req, "调薪已生效");
        redirect(req, resp, "/mgr/salary/adjust?empNo=" + cmd.getEmpNo());
    }
}
