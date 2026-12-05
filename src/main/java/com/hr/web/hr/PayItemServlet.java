package com.hr.web.hr;

import com.hr.model.dto.PayItemsCmd;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /hr/pay-items：HR 维护补贴和 N 薪（设计见 01 文档 §5.4.5）。
 * 列表不包含基本月薪；本人那一行只读，不能调整自己的薪酬构成。
 */
@WebServlet("/hr/pay-items")
public class PayItemServlet extends BaseServlet {

    @Override
    /** GET：按部门、关键词筛选薪酬构成列表。 */
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer deptId = Params.filterInt(req, "deptId");
        String keyword = Params.str(req, "keyword");
        req.setAttribute("rows", app().salary.listPayItems(deptId, keyword));
        req.setAttribute("departments", app().profile.departments());
        req.setAttribute("deptId", deptId);
        req.setAttribute("keyword", keyword);
        render(req, resp, "hr/pay-items");
    }

    @Override
    /** POST：保存某一行的补贴与 N 薪，成功后带筛选条件跳回列表。 */
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        PayItemsCmd cmd = new PayItemsCmd();
        cmd.setEmpNo(Params.requiredInt(req, "empNo", "工号"));
        cmd.setAllowance(Params.decimal(req, "allowance", "补贴"));
        cmd.setMonthsPerYear(Params.decimal(req, "monthsPerYear", "N 薪"));
        cmd.setReason(Params.requiredText(req, "reason", "调整原因", 200));
        cmd.setExpectedVersion(Params.requiredInt(req, "version", "版本"));
        app().salary.updatePayItems(cmd, me(req));
        success(req, "已更新 " + cmd.getEmpNo() + " 的薪酬构成");
        redirect(req, resp, listUrl(req));
    }

    /** 跳回列表时保留部门、关键词筛选条件。 */
    private static String listUrl(HttpServletRequest req) {
        Integer deptId = Params.filterInt(req, "deptId");
        String keyword = Params.str(req, "keyword");
        StringBuilder url = new StringBuilder("/hr/pay-items");
        char sep = '?';
        if (deptId != null) {
            url.append(sep).append("deptId=").append(deptId);
            sep = '&';
        }
        if (keyword != null) {
            url.append(sep).append("keyword=")
                    .append(java.net.URLEncoder.encode(keyword, java.nio.charset.StandardCharsets.UTF_8));
        }
        return url.toString();
    }
}
