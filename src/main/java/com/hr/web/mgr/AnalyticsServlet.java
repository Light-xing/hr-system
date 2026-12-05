package com.hr.web.mgr;

import com.hr.exception.NotFoundException;
import com.hr.service.AnalyticsService;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /mgr/analytics：数据分析页（R8），左栏按部门选人（最多 8 人），右栏五张图表。
 * 图表数据由 /mgr/analytics/data 以 JSON 返回，仅管理者可访问。
 */
@WebServlet({"/mgr/analytics", "/mgr/analytics/*"})
public class AnalyticsServlet extends BaseServlet {

    /** 页面与图表数据接口按子路径分派，未知子路径返回 404。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (subPath(req)) {
            case "/" -> page(req, resp);
            case "/data" -> data(req, resp);
            default -> throw new NotFoundException();
        }
    }

    /** 分析页：输出可选员工、部门分组和选人上限。 */
    private void page(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("employees", app().analytics.pickable(me(req)));
        req.setAttribute("departments", app().profile.departments());
        req.setAttribute("max", AnalyticsService.MAX_PICK);
        render(req, resp, "mgr/analytics");
    }

    /** 图表数据：按工号列表返回五组图表序列。 */
    private void data(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        json(resp, app().analytics.data(Params.intList(req, "empNos", "员工"), me(req)));
    }
}
