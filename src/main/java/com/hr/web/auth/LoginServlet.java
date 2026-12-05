package com.hr.web.auth;

import com.hr.exception.BizException;
import com.hr.model.dto.LoginUser;
import com.hr.util.Csrf;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/** /login：登录页与登录（R4：已离职账号提示“账号已失效”）。 */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (currentUser(req) != null) {
            redirect(req, resp, "/me/home");
            return;
        }
        if ("1".equals(req.getParameter("expired"))) {
            req.setAttribute("error", "账号已失效，请重新登录");
        }
        render(req, resp, "auth/login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = Params.str(req, "username");
        String password = req.getParameter("password");
        LoginUser user;
        try {
            user = app().auth.login(username, password);
        } catch (BizException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("username", username);
            render(req, resp, "auth/login");
            return;
        }
        // 防会话固定：丢弃登录前的会话，重新建一个
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession s = req.getSession(true);
        s.setAttribute(LOGIN_USER, user);
        s.setAttribute(Csrf.SESSION_KEY, Csrf.newToken());
        redirect(req, resp, user.isMustChangePwd() ? "/me/password" : "/me/home");
    }
}
