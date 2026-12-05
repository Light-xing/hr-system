package com.hr.web.me;

import com.hr.exception.BizException;
import com.hr.model.dto.LoginUser;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /me/password：修改密码（R2）。新建用户或重置密码后，AuthFilter 会强制先来这里。
 * 需要保留输入的页面在 doPost 里自己捕获 BizException，回填后重新渲染（其余页面交给 BaseServlet 处理）。
 */
@WebServlet("/me/password")
public class PasswordServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("forced", me(req).isMustChangePwd());
        render(req, resp, "me/password");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        try {
            app().auth.changePassword(me, req.getParameter("oldPassword"), req.getParameter("newPassword"),
                    req.getParameter("confirmPassword"));
        } catch (BizException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("forced", me.isMustChangePwd());
            render(req, resp, "me/password");
            return;
        }
        req.getSession().setAttribute(LOGIN_USER, me);
        success(req, "密码已修改");
        redirect(req, resp, "/me/home");
    }
}
