package com.hr.web.me;

import com.hr.exception.BizException;
import com.hr.model.dto.LoginUser;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** /me/achievements：本人业绩列表与追加；业绩只增不改，提交后等待 HR 确认。 */
@WebServlet("/me/achievements")
public class MyAchievementServlet extends BaseServlet {

    /** 读取本人业绩、周期名称与当前开放周期。 */
    private void load(HttpServletRequest req) {
        LoginUser me = me(req);
        req.setAttribute("rows", app().achievements.listMine(me.getEmpNo()));
        req.setAttribute("cycleNames", app().achievements.cycleNames());
        req.setAttribute("openCycle", app().achievements.openCycle());
    }

    /** 展示业绩列表与追加表单。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        load(req);
        render(req, resp, "me/achievements");
    }

    /** 追加一条业绩到当前开放周期，失败时回填表单。 */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        String title = null;
        String detail = null;
        try {
            title = Params.requiredText(req, "title", "业绩标题", 100);
            detail = Params.requiredText(req, "detail", "业绩内容", 2000);
            app().achievements.submit(me.getEmpNo(), title, detail);
            success(req, "已提交，等待 HR 确认");
            redirect(req, resp, "/me/achievements");
        } catch (BizException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("draftTitle", title);
            req.setAttribute("draftDetail", detail);
            load(req);
            render(req, resp, "me/achievements");
        }
    }
}
