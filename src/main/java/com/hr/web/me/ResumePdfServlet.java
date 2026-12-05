package com.hr.web.me;

import com.hr.service.PdfService;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/** /me/resume.pdf：下载本人简历；未指定 custom 时导出全量信息。 */
@WebServlet("/me/resume.pdf")
public class ResumePdfServlet extends BaseServlet {

    /** 按 s 参数收集细分分区，工号只取当前登录身份。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Set<String> sections = null;
        if (Params.bool(req, "custom")) {
            sections = new LinkedHashSet<>();
            for (String s : Params.strList(req, "s")) {
                if (PdfService.ALL_SECTIONS.contains(s)) {
                    sections.add(s);
                }
            }
        }
        pdf(resp, app().pdf.resume(me(req).getEmpNo(), sections));
    }
}
