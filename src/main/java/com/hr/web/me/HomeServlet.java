package com.hr.web.me;

import com.hr.model.dto.LoginUser;
import com.hr.model.entity.Employee;
import com.hr.util.DateFmt;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;

/** /me/home：个人首页，展示本人档案、司龄勋章和按角色显示的待办统计。 */
@WebServlet("/me/home")
public class HomeServlet extends BaseServlet {

    /** 读取本人档案、勋章与待办数，渲染首页。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        Employee emp = app().profile.get(me.getEmpNo());
        req.setAttribute("emp", emp);
        req.setAttribute("tenureText", DateFmt.tenure(emp.getHireDate(), LocalDate.now()));
        req.setAttribute("badges", app().timeline.badges(me.getEmpNo()));
        req.setAttribute("myPending", app().achievements.countMinePending(me.getEmpNo()));
        req.setAttribute("latestRating", app().perf.latestRatingOf(me.getEmpNo()).orElse(null));
        if (me.isHr()) {
            req.setAttribute("reviewPending", app().achievements.countPendingForReviewer(me));
        }
        if (me.isManager()) {
            req.setAttribute("currentCycle", app().perf.currentCycle());
            req.setAttribute("draftCount", app().rewards.countDrafts());
        }
        render(req, resp, "me/home");
    }
}
