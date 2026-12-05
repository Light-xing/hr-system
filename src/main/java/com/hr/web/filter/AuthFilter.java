package com.hr.web.filter;

import com.hr.bootstrap.AppContext;
import com.hr.model.dto.LoginUser;
import com.hr.service.AuthService;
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
 * 登录态 → 账号是否仍有效（每次请求查库复核，离职后下一次请求即失效）→ 是否需要先改密 → URL 前缀与角色是否匹配。
 * /hr/* 只允许 HR，/mgr/* 只允许管理者，/me/* 三种角色都可访问。
 */
public class AuthFilter extends HttpFilter {
    private transient AuthService auth;

    @Override
    public void init() {
        auth = AppContext.of(getServletContext()).auth;
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String ctx = req.getContextPath();
        // 必须用容器规范化后的路径，不能用 getRequestURI()：否则 //mgr/…、/static/../mgr/… 可绕过前缀判断
        String path = BaseServlet.normalizedPath(req);
        if (isPublic(path)) {
            // 静态资源每次先向服务器确认（ETag 未变则 304）：没有这一行时浏览器会按启发式规则直接用旧缓存，
            // 换了 Logo、改了样式之后用户仍看到旧文件
            if (path.startsWith("/static/")) {
                resp.setHeader("Cache-Control", "no-cache");
            }
            chain.doFilter(req, resp);
            return;
        }
        boolean ajax = BaseServlet.isAjax(req);
        HttpSession s = req.getSession(false);
        LoginUser me = BaseServlet.currentUser(req);
        if (me == null) {
            if (ajax) {
                BaseServlet.writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED, JsonUtil.fail("请先登录"));
            } else {
                resp.sendRedirect(ctx + "/login");
            }
            return;
        }
        if (!auth.isActive(me.getAccountId())) {
            s.invalidate();
            if (ajax) {
                BaseServlet.writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED, JsonUtil.fail("账号已失效"));
            } else {
                resp.sendRedirect(ctx + "/login?expired=1");
            }
            return;
        }
        if (me.isMustChangePwd() && !path.equals("/me/password") && !path.equals("/logout")) {
            if (ajax) {
                BaseServlet.writeJson(resp, HttpServletResponse.SC_FORBIDDEN, JsonUtil.fail("请先修改初始密码"));
            } else {
                resp.sendRedirect(ctx + "/me/password");
            }
            return;
        }
        boolean hrArea = path.equals("/hr") || path.startsWith("/hr/");
        boolean mgrArea = path.equals("/mgr") || path.startsWith("/mgr/");
        if ((hrArea && !me.isHr()) || (mgrArea && !me.isManager())) {
            if (ajax) {
                BaseServlet.writeJson(resp, HttpServletResponse.SC_FORBIDDEN, JsonUtil.fail("无权访问"));
            } else {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            }
            return;
        }
        // 登录后的页面不允许缓存：退出后按“后退”不会看到旧页面
        resp.setHeader("Cache-Control", "no-store");
        chain.doFilter(req, resp);
    }

    private static boolean isPublic(String path) {
        return path.equals("/login") || path.startsWith("/static/") || path.equals("/favicon.ico");
    }
}
