package com.hr.web.me;

import com.hr.model.dto.LoginUser;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /me/timeline：本人的成长时间轴（F4）。工号取自 session。
 */
@WebServlet("/me/timeline")
public class TimelineServlet extends BaseServlet {

    /** 组装本人的事件、勋章与档案摘要后渲染时间轴页。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        req.setAttribute("events", app().timeline.timeline(me.getEmpNo()));
        req.setAttribute("badges", app().timeline.badges(me.getEmpNo()));
        req.setAttribute("subject", app().timeline.subject(me.getEmpNo()));
        req.setAttribute("self", true);
        render(req, resp, "me/timeline");
    }
}
