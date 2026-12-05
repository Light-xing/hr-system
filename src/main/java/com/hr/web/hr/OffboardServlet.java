package com.hr.web.hr;

import com.hr.exception.BizException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.OffboardCmd;
import com.hr.model.enums.Rehire;
import com.hr.model.enums.ResignType;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;

/**
 * /hr/offboard：离职办理向导（R4 + F5）。GET 向导与完成页，POST 预览（JSON）与确认办理。
 * 办理完成后离职记录 id 只保存在 session 里，下载证明的接口不接受任何 id 参数。
 */
@WebServlet({"/hr/offboard", "/hr/offboard/*"})
public class OffboardServlet extends BaseServlet {

    @Override
    /** GET 分派：/ 办理向导、/done 完成页、/cert.pdf 本次办理的离职证明。 */
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (subPath(req)) {
            case "/" -> form(req, resp);
            case "/done" -> done(req, resp);
            case "/cert.pdf" -> cert(req, resp);
            default -> throw new NotFoundException();
        }
    }

    @Override
    /** POST 分派：/preview 只算不写，/ 确认办理。 */
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (subPath(req)) {
            case "/preview" -> preview(req, resp);
            case "/" -> offboard(req, resp);
            default -> throw new NotFoundException();
        }
    }

    /** 办理向导：在职员工、类型、回聘意见与今天的日期。 */
    private void form(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer selected = Params.filterInt(req, "empNo");
        loadForm(req, selected);
        render(req, resp, "hr/offboard");
    }

    /** 预览补偿：返回 SeveranceResult，不写数据库。 */
    private void preview(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        OffboardCmd cmd = command(req);
        if (cmd.getRehire() == null) {
            cmd.setRehire(Rehire.TBD);
        }
        json(resp, app().severance.preview(cmd, me(req)));
    }

    /** 确认办理：服务端重新计算补偿；失败时回填表单。 */
    private void offboard(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        OffboardCmd cmd = new OffboardCmd();
        try {
            fill(cmd, req);
            cmd.setConfirmed(Params.bool(req, "confirmed"));
            int id = app().severance.offboard(cmd, me(req));
            req.getSession().setAttribute("lastResignationId", id);
            success(req, "离职办理完成");
            redirect(req, resp, "/hr/offboard/done");
        } catch (BizException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("form", cmd);
            loadForm(req, cmd.getEmpNo() > 0 ? cmd.getEmpNo() : null);
            render(req, resp, "hr/offboard");
        }
    }

    /** 完成页：只读取 session 里本次办理的记录 id。 */
    private void done(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Object saved = session == null ? null : session.getAttribute("lastResignationId");
        if (!(saved instanceof Integer id)) {
            redirect(req, resp, "/hr/offboard");
            return;
        }
        req.setAttribute("done", app().severance.handledSummary(id, me(req)));
        render(req, resp, "hr/offboard-done");
    }

    /** 离职证明：id 只从 session 取；先做经办人权限校验，再生成 PDF。 */
    private void cert(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        Object saved = session == null ? null : session.getAttribute("lastResignationId");
        if (!(saved instanceof Integer id)) {
            throw new NotFoundException();
        }
        app().severance.handledSummary(id, me(req));
        pdf(resp, app().pdf.separationCert(id));
    }

    /** 组装离职命令；解析失败时由调用方决定是回填还是 JSON 提示。 */
    private static OffboardCmd command(HttpServletRequest req) {
        OffboardCmd cmd = new OffboardCmd();
        fill(cmd, req);
        return cmd;
    }

    /** 把请求参数写入命令对象。 */
    private static void fill(OffboardCmd cmd, HttpServletRequest req) {
        cmd.setEmpNo(Params.requiredInt(req, "empNo", "员工工号"));
        cmd.setType(Params.enumOf(req, "type", ResignType.class, "离职类型"));
        cmd.setLastDay(Params.date(req, "lastDay", "最后工作日"));
        cmd.setRehire(Params.optionalEnum(req, "rehire", Rehire.class, "回聘意见"));
        cmd.setReason(Params.text(req, "reason", "离职原因", 300));
    }

    /** 向导页需要的只读选项；回填时重新设置。 */
    private void loadForm(HttpServletRequest req, Integer selected) {
        req.setAttribute("candidates", app().severance.candidates(me(req)));
        req.setAttribute("types", ResignType.values());
        req.setAttribute("rehires", Rehire.values());
        req.setAttribute("today", LocalDate.now());
        req.setAttribute("selected", selected);
    }
}
