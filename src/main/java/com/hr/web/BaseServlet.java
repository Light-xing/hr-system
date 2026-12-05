package com.hr.web;

import com.hr.bootstrap.AppContext;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.view.PdfFile;
import com.hr.util.Flash;
import com.hr.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 模板方法：统一处理渲染、跳转、JSON、PDF 输出与异常。
 * ForbiddenException → 403；NotFoundException → 404；未捕获的 BizException 写入 flash 后跳回来源页
 * （AJAX 请求返回 {ok:false}）；其他异常记录日志后显示 500 页，不向用户暴露堆栈。
 */
public abstract class BaseServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(BaseServlet.class.getName());
    public static final String LOGIN_USER = "loginUser";
    protected static final String VIEW_ROOT = "/WEB-INF/jsp/";

    protected AppContext app() {
        return AppContext.of(getServletContext());
    }

    /** 当前登录身份。受保护路径上 AuthFilter 已保证存在。 */
    protected LoginUser me(HttpServletRequest req) {
        LoginUser u = currentUser(req);
        if (u == null) {
            throw new ForbiddenException("请先登录");
        }
        return u;
    }

    public static LoginUser currentUser(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        Object u = s == null ? null : s.getAttribute(LOGIN_USER);
        return u instanceof LoginUser lu ? lu : null;
    }

    /** 子路径：/hr/users/new → "/new"；没有子路径时返回 "/"。 */
    protected String subPath(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null || p.isEmpty() ? "/" : p;
    }

    /** 转发到 /WEB-INF/jsp/{view}.jsp；同时取出 flash 提示并准备导航角标。 */
    protected void render(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        Flash f = Flash.take(req.getSession(false));
        if (f != null) {
            req.setAttribute("flash", f);
        }
        navCounts(req);
        req.getRequestDispatcher(VIEW_ROOT + view + ".jsp").forward(req, resp);
    }

    /** 侧栏角标：HR 的“待我确认”业绩数、管理者的待确认奖金草稿数。失败不影响页面。 */
    private void navCounts(HttpServletRequest req) {
        LoginUser u = currentUser(req);
        if (u == null) {
            return;
        }
        try {
            if (u.isHr()) {
                req.setAttribute("navPendingReview", app().achievements.countPendingForReviewer(u));
            } else if (u.isManager()) {
                req.setAttribute("navDrafts", app().rewards.countDrafts());
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "读取导航角标失败", e);
        }
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    protected void json(HttpServletResponse resp, Object data) throws IOException {
        writeJson(resp, HttpServletResponse.SC_OK, JsonUtil.ok(data));
    }

    public static void writeJson(HttpServletResponse resp, int status, String body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(body);
    }

    /** PDF 下载：中文文件名用 RFC 6266 的 filename* 写法，另给一个 ASCII 回退名。 */
    protected void pdf(HttpServletResponse resp, PdfFile file) throws IOException {
        String encoded = URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        resp.setContentType("application/pdf");
        resp.setHeader("Content-Disposition",
                "attachment; filename=\"document.pdf\"; filename*=UTF-8''" + encoded);
        resp.setHeader("Cache-Control", "no-store");
        resp.setContentLength(file.getContent().length);
        resp.getOutputStream().write(file.getContent());
    }

    protected void success(HttpServletRequest req, String msg) {
        Flash.success(req.getSession(), msg);
    }

    protected void info(HttpServletRequest req, String msg) {
        Flash.info(req.getSession(), msg);
    }

    /** fetch 请求（http.js 统一加 X-Requested-With: fetch）以及 JSON 接口路径按 AJAX 处理。 */
    public static boolean isAjax(HttpServletRequest req) {
        String xr = req.getHeader("X-Requested-With");
        String accept = req.getHeader("Accept");
        String uri = req.getRequestURI();
        return "fetch".equalsIgnoreCase(xr) || "XMLHttpRequest".equalsIgnoreCase(xr)
                || (accept != null && accept.contains("application/json") && !accept.contains("text/html"))
                || uri.endsWith("/data") || uri.endsWith("/preview");
    }

    /**
     * 容器规范化之后的应用内路径（已解码，已去掉 //、/./、/../ 与 ;参数）。
     * 过滤器必须用它判断前缀：getRequestURI() 是原始文本，"//mgr/…"、"/static/../mgr/…"、"/%6dgr/…"
     * 都能绕过按原始文本做的前缀判断，却会被 Servlet 映射到真正的 /mgr/… 页面。
     */
    public static String normalizedPath(HttpServletRequest req) {
        String servletPath = req.getServletPath();
        String pathInfo = req.getPathInfo();
        return (servletPath == null ? "" : servletPath) + (pathInfo == null ? "" : pathInfo);
    }

    /** /hr/* 只允许 HR，/mgr/* 只允许管理者。与 AuthFilter 重复校验一次，作为纵深防御。 */
    private static void requireAreaRole(HttpServletRequest req) {
        String path = normalizedPath(req);
        LoginUser u = currentUser(req);
        boolean hrArea = path.equals("/hr") || path.startsWith("/hr/");
        boolean mgrArea = path.equals("/mgr") || path.startsWith("/mgr/");
        if ((hrArea && (u == null || !u.isHr())) || (mgrArea && (u == null || !u.isManager()))) {
            throw new ForbiddenException();
        }
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            requireAreaRole(req);
            super.service(req, resp);
        } catch (ForbiddenException e) {
            fail(req, resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (NotFoundException e) {
            fail(req, resp, HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (BizException e) {
            if (isAjax(req)) {
                writeJson(resp, HttpServletResponse.SC_OK, JsonUtil.fail(e.getMessage()));
                return;
            }
            if (resp.isCommitted()) {
                LOG.warning("响应已提交，无法回显业务提示：" + e.getMessage());
                return;
            }
            Flash.error(req.getSession(), e.getMessage());
            resp.sendRedirect(backUrl(req));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "请求处理失败：" + req.getMethod() + " " + req.getRequestURI(), e);
            fail(req, resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "系统繁忙，请稍后再试");
        }
    }

    private static void fail(HttpServletRequest req, HttpServletResponse resp, int status, String msg)
            throws IOException {
        if (resp.isCommitted()) {
            return;
        }
        if (isAjax(req)) {
            writeJson(resp, status, JsonUtil.fail(msg));
            return;
        }
        req.setAttribute("errorMessage", msg);
        resp.sendError(status);
    }

    /** BizException 之后的去处：POST 回到同源来源页，否则回到同一路径；GET 回到首页（避免循环）。 */
    private static String backUrl(HttpServletRequest req) {
        String ctx = req.getContextPath();
        if ("POST".equalsIgnoreCase(req.getMethod())) {
            String ref = req.getHeader("Referer");
            if (ref != null) {
                try {
                    URI u = URI.create(ref);
                    boolean sameHost = u.getHost() == null || u.getHost().equalsIgnoreCase(req.getServerName());
                    int port = u.getPort() == -1 ? ("https".equalsIgnoreCase(u.getScheme()) ? 443 : 80) : u.getPort();
                    boolean samePort = u.getHost() == null || port == req.getServerPort();
                    String path = u.getRawPath();
                    if (sameHost && samePort && path != null && path.startsWith(ctx + "/")) {
                        return path + (u.getRawQuery() == null ? "" : "?" + u.getRawQuery());
                    }
                } catch (IllegalArgumentException ignore) {
                    // 来源页地址不合法时退回到默认去处
                }
            }
            return req.getRequestURI();
        }
        return ctx + "/me/home";
    }
}
