package com.hr.web.hr;

import com.hr.exception.BizException;
import com.hr.model.dto.view.ReviewResult;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /hr/achievements：HR 的业绩确认队列（R7）。GET 列出待确认业绩，POST 批量确认或驳回。
 * 本人业绩和已关闭周期的记录由 Service/SQL 排除，不在页面出现。
 */
@WebServlet("/hr/achievements")
public class AchievementReviewServlet extends BaseServlet {

    @Override
    /** GET：按部门、周期筛选待确认业绩。 */
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer deptId = Params.filterInt(req, "deptId");
        Integer cycleId = Params.filterInt(req, "cycleId");
        req.setAttribute("rows", app().achievements.pendingQueue(me(req), deptId, cycleId));
        req.setAttribute("departments", app().profile.departments());
        req.setAttribute("cycles", app().achievements.cycles());
        req.setAttribute("deptId", deptId);
        req.setAttribute("cycleId", cycleId);
        render(req, resp, "hr/achievements");
    }

    @Override
    /** POST：action=approve 确认所选，action=reject 驳回所选；完成后带筛选条件跳回列表。 */
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var ids = Params.intList(req, "ids", "业绩");
        String action = Params.str(req, "action");
        if (!"approve".equals(action) && !"reject".equals(action)) {
            throw new BizException("参数格式不正确：审核操作");
        }
        String comment = Params.text(req, "comment", "审核意见", 200);
        ReviewResult result = app().achievements.review(ids, "approve".equals(action), comment, me(req));
        success(req, "成功 " + result.getSuccess() + " 条，跳过 " + result.getSkipped()
                + " 条（已处理、本人或周期已关闭）");
        redirect(req, resp, listUrl(req));
    }

    /** 跳回列表时保留部门、周期筛选条件。 */
    private static String listUrl(HttpServletRequest req) {
        Integer deptId = Params.filterInt(req, "deptId");
        Integer cycleId = Params.filterInt(req, "cycleId");
        StringBuilder url = new StringBuilder("/hr/achievements");
        char sep = '?';
        if (deptId != null) {
            url.append(sep).append("deptId=").append(deptId);
            sep = '&';
        }
        if (cycleId != null) {
            url.append(sep).append("cycleId=").append(cycleId);
        }
        return url.toString();
    }
}
