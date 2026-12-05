package com.hr.web.filter;

import com.hr.util.Csrf;
import com.hr.util.JsonUtil;
import com.hr.web.BaseServlet;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * CSRF 校验：除 POST /login（登录前还没有会话）外，所有写请求都要带与 session 中一致的 token——
 * 表单用隐藏字段 _csrf，fetch 用请求头 X-CSRF-Token。
 */
public class CsrfFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String m = req.getMethod();
        boolean write = "POST".equals(m) || "PUT".equals(m) || "PATCH".equals(m) || "DELETE".equals(m);
        String path = BaseServlet.normalizedPath(req);
        if (write && !path.equals("/login")) {
            HttpSession s = req.getSession(false);
            String expected = s == null ? null : (String) s.getAttribute(Csrf.SESSION_KEY);
            String actual = req.getHeader(Csrf.HEADER);
            if (actual == null) {
                actual = req.getParameter(Csrf.PARAM);
            }
            if (!Csrf.matches(expected, actual)) {
                if (BaseServlet.isAjax(req)) {
                    BaseServlet.writeJson(resp, HttpServletResponse.SC_FORBIDDEN, JsonUtil.fail("页面已过期，请刷新后重试"));
                } else {
                    req.setAttribute("errorMessage", "页面已过期，请刷新后重试");
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                }
                return;
            }
        }
        chain.doFilter(req, resp);
    }
}
