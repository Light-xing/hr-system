package com.hr.web.mgr;

import com.hr.exception.NotFoundException;
import com.hr.model.dto.view.ResignedView;
import com.hr.model.enums.Rehire;
import com.hr.model.enums.ResignType;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /mgr/resigned：离职员工库（R4 F5），全系统唯一能查看离职员工的地方，仅管理者可访问。
 * 列表、只读详情与离职证明下载按子路径分派。
 */
@WebServlet({"/mgr/resigned", "/mgr/resigned/*"})
public class ResignedServlet extends BaseServlet {

    /** 列表、详情、证明下载按子路径分派，未知子路径返回 404。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (subPath(req)) {
            case "/" -> list(req, resp);
            case "/view" -> view(req, resp);
            case "/cert.pdf" -> cert(req, resp);
            default -> throw new NotFoundException();
        }
    }

    /** 离职员工列表：按离职类型和可否回聘筛选，并回显筛选条件。 */
    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        ResignType type = Params.filterEnum(req, "type", ResignType.class);
        Rehire rehire = Params.filterEnum(req, "rehire", Rehire.class);
        req.setAttribute("rows", app().severance.listResigned(type, rehire, me(req)));
        req.setAttribute("types", ResignType.values());
        req.setAttribute("rehires", Rehire.values());
        req.setAttribute("type", type);
        req.setAttribute("rehire", rehire);
        render(req, resp, "mgr/resigned");
    }

    /** 离职详情：离职记录、补偿明细与原个人档案（只读）。 */
    private void view(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int empNo = Params.requiredInt(req, "empNo", "工号");
        ResignedView rv = app().severance.resignedDetail(empNo, me(req));
        req.setAttribute("rv", rv);
        req.setAttribute("view", rv.getProfile());
        render(req, resp, "mgr/resigned-view");
    }

    /** 重新下载离职证明，按证明编号定位离职记录。 */
    private void cert(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int id = Params.requiredInt(req, "id", "证明编号");
        pdf(resp, app().pdf.separationCert(id));
    }
}
