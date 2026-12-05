package com.hr.web.me;

import com.hr.exception.BizException;
import com.hr.model.dto.LoginUser;
import com.hr.model.entity.WorkHistory;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** /me/history：本人曾经就职经历，列表只读，追加记录只增不改。 */
@WebServlet("/me/history")
public class WorkHistoryServlet extends BaseServlet {

    /** 读取本人就职经历与档案（用于结束日期上限）。 */
    private void load(HttpServletRequest req) {
        LoginUser me = me(req);
        req.setAttribute("rows", app().profile.listHistory(me.getEmpNo()));
        req.setAttribute("emp", app().profile.get(me.getEmpNo()));
    }

    /** 展示曾经就职经历与追加表单。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        load(req);
        render(req, resp, "me/history");
    }

    /** 追加一条就职经历，失败时回填表单。 */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        WorkHistory draft = new WorkHistory();
        try {
            draft.setCompany(Params.requiredText(req, "company", "公司名称", 100));
            draft.setPosition(Params.requiredText(req, "position", "职位", 50));
            draft.setStartDate(Params.date(req, "startDate", "开始日期"));
            draft.setEndDate(Params.date(req, "endDate", "结束日期"));
            draft.setDescription(Params.text(req, "description", "工作描述", 500));
            app().profile.addHistory(me.getEmpNo(), draft);
            success(req, "已追加一条就职经历");
            redirect(req, resp, "/me/history");
        } catch (BizException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("draft", draft);
            load(req);
            render(req, resp, "me/history");
        }
    }
}
