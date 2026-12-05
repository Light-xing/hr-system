package com.hr.web.me;

import com.hr.exception.NotFoundException;
import com.hr.model.dto.LoginUser;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /me/package：我的总包（F3）。工号一律取 session 中的本人，/data 不接受任何工号参数（越权用例 A6）。
 */
@WebServlet({"/me/package", "/me/package/*"})
public class PackageServlet extends BaseServlet {

    /** 页面与数据接口按子路径分派："/" 渲染页面，"/data" 返回 JSON。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        String path = subPath(req);
        if ("/".equals(path)) {
            req.setAttribute("pkg", app().packages.view(me.getEmpNo()));
            render(req, resp, "me/package");
            return;
        }
        if ("/data".equals(path)) {
            json(resp, app().packages.view(me.getEmpNo()));
            return;
        }
        throw new NotFoundException();
    }
}
