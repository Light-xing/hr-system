<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>登录 · 人事管理系统</title>
  <link rel="icon" href="${ctx}/static/img/favicon.svg" type="image/svg+xml">
  <link rel="stylesheet" href="${ctx}/static/css/main.css">
</head>
<body class="auth" data-page="login">
<main class="auth__panel">
  <img class="auth__logo" src="${ctx}/static/img/logo.svg" alt="">
  <h1 class="auth__title">人事管理系统</h1>
  <c:if test="${not empty error}">
  <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
  </c:if>
  <form class="form auth__form" method="post" action="${ctx}/login">
    <label class="form__field">
      <span class="form__label">用户名</span>
      <input class="input" name="username" value="${fn:escapeXml(username)}" maxlength="30" required autocomplete="username" autofocus>
    </label>
    <label class="form__field">
      <span class="form__label">密码</span>
      <input class="input" type="password" name="password" maxlength="64" required autocomplete="current-password">
    </label>
    <button class="btn btn--primary btn--block" type="submit">登录</button>
  </form>
</main>
</body>
</html>
