<%@ tag pageEncoding="UTF-8" body-content="scriptless" description="页面骨架：侧栏（按角色渲染）、顶栏、flash 提示、内容区、页面脚本插槽" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="nav" required="false" description="当前导航项的键，见视图契约 §2.2" %>
<%@ attribute name="pageId" required="false" description="页面标识，输出到 body[data-page]，供样式与脚本定位" %>
<%@ attribute name="scripts" fragment="true" required="false" description="页面专属脚本" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<c:set var="u" value="${sessionScope.loginUser}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="csrf-token" content="${fn:escapeXml(sessionScope.csrfToken)}">
  <meta name="context-path" content="${fn:escapeXml(ctx)}">
  <title>${fn:escapeXml(title)} · 人事管理系统</title>
  <link rel="icon" href="${ctx}/static/img/favicon.svg" type="image/svg+xml">
  <link rel="stylesheet" href="${ctx}/static/css/main.css">
</head>
<body data-page="${fn:escapeXml(pageId)}" data-role="${u.role}">
<div class="shell">
  <aside class="shell__sidebar">
    <a class="brand" href="${ctx}/me/home"><img class="brand__logo" src="${ctx}/static/img/logo.svg" alt=""><span class="brand__name">人事管理系统</span></a>
    <c:if test="${not empty u}">
    <nav class="nav" aria-label="主导航">
      <div class="nav__group">
        <div class="nav__title">我的</div>
        <a class="nav__link${nav eq 'home' ? ' is-active' : ''}" href="${ctx}/me/home"${nav eq 'home' ? ' aria-current="page"' : ''}>首页</a>
        <a class="nav__link${nav eq 'profile' ? ' is-active' : ''}" href="${ctx}/me/profile"${nav eq 'profile' ? ' aria-current="page"' : ''}>个人信息</a>
        <a class="nav__link${nav eq 'history' ? ' is-active' : ''}" href="${ctx}/me/history"${nav eq 'history' ? ' aria-current="page"' : ''}>曾经就职</a>
        <a class="nav__link${nav eq 'achievements' ? ' is-active' : ''}" href="${ctx}/me/achievements"${nav eq 'achievements' ? ' aria-current="page"' : ''}>我的业绩</a>
        <a class="nav__link${nav eq 'package' ? ' is-active' : ''}" href="${ctx}/me/package"${nav eq 'package' ? ' aria-current="page"' : ''}>我的总包</a>
        <a class="nav__link${nav eq 'timeline' ? ' is-active' : ''}" href="${ctx}/me/timeline"${nav eq 'timeline' ? ' aria-current="page"' : ''}>成长时间轴</a>
        <a class="nav__link" href="${ctx}/me/resume.pdf" download>下载简历</a>
        <a class="nav__link${nav eq 'password' ? ' is-active' : ''}" href="${ctx}/me/password"${nav eq 'password' ? ' aria-current="page"' : ''}>修改密码</a>
      </div>
      <c:if test="${u.hr}">
      <div class="nav__group">
        <div class="nav__title">人事工作台</div>
        <a class="nav__link${nav eq 'hr-users' ? ' is-active' : ''}" href="${ctx}/hr/users"${nav eq 'hr-users' ? ' aria-current="page"' : ''}>用户管理</a>
        <a class="nav__link${nav eq 'hr-achievements' ? ' is-active' : ''}" href="${ctx}/hr/achievements"${nav eq 'hr-achievements' ? ' aria-current="page"' : ''}>业绩确认<c:if test="${navPendingReview gt 0}"><span class="nav__badge">${navPendingReview}</span></c:if></a>
        <a class="nav__link${nav eq 'hr-pay-items' ? ' is-active' : ''}" href="${ctx}/hr/pay-items"${nav eq 'hr-pay-items' ? ' aria-current="page"' : ''}>薪酬构成</a>
        <a class="nav__link${nav eq 'hr-offboard' ? ' is-active' : ''}" href="${ctx}/hr/offboard"${nav eq 'hr-offboard' ? ' aria-current="page"' : ''}>离职办理</a>
      </div>
      </c:if>
      <c:if test="${u.manager}">
      <div class="nav__group">
        <div class="nav__title">管理中心</div>
        <a class="nav__link${nav eq 'mgr-employees' ? ' is-active' : ''}" href="${ctx}/mgr/employees"${nav eq 'mgr-employees' ? ' aria-current="page"' : ''}>员工档案</a>
        <a class="nav__link${nav eq 'mgr-salary' ? ' is-active' : ''}" href="${ctx}/mgr/salary/adjust"${nav eq 'mgr-salary' ? ' aria-current="page"' : ''}>调薪决策台</a>
        <a class="nav__link${nav eq 'mgr-calibrate' ? ' is-active' : ''}" href="${ctx}/mgr/perf/calibrate"${nav eq 'mgr-calibrate' ? ' aria-current="page"' : ''}>绩效校准</a>
        <a class="nav__link${nav eq 'mgr-rewards' ? ' is-active' : ''}" href="${ctx}/mgr/rewards"${nav eq 'mgr-rewards' ? ' aria-current="page"' : ''}>特别奖励<c:if test="${navDrafts gt 0}"><span class="nav__badge">${navDrafts}</span></c:if></a>
        <a class="nav__link${nav eq 'mgr-analytics' ? ' is-active' : ''}" href="${ctx}/mgr/analytics"${nav eq 'mgr-analytics' ? ' aria-current="page"' : ''}>数据分析</a>
        <a class="nav__link${nav eq 'mgr-resigned' ? ' is-active' : ''}" href="${ctx}/mgr/resigned"${nav eq 'mgr-resigned' ? ' aria-current="page"' : ''}>离职员工库</a>
      </div>
      </c:if>
    </nav>
    </c:if>
  </aside>
  <div class="shell__main">
    <header class="topbar">
      <h1 class="topbar__title">${fn:escapeXml(title)}</h1>
      <c:if test="${not empty u}">
      <div class="topbar__user">
        <span class="topbar__name"><c:out value="${u.name}"/></span>
        <span class="badge badge--role" data-role="${u.role}"><c:out value="${u.roleLabel}"/></span>
        <form class="topbar__logout" method="post" action="${ctx}/logout"><t:csrf/><button type="submit" class="btn btn--ghost btn--sm">退出</button></form>
      </div>
      </c:if>
    </header>
    <c:if test="${not empty flash}">
    <div class="flash flash--${flash.type}" role="${flash.type eq 'error' ? 'alert' : 'status'}" data-flash><c:out value="${flash.msg}"/></div>
    </c:if>
    <main class="content" id="main">
      <jsp:doBody/>
    </main>
  </div>
</div>
<script type="module" src="${ctx}/static/js/core/app.js"></script>
<jsp:invoke fragment="scripts"/>
</body>
</html>
