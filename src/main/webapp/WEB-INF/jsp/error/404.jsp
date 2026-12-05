<%@ page contentType="text/html;charset=UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="页面不存在" pageId="error">
  <section class="error-page" data-status="404">
    <p class="error-page__code">404</p>
    <p class="error-page__msg"><c:out value="${empty errorMessage ? '页面不存在' : errorMessage}"/></p>
    <a class="btn btn--primary" href="${ctx}/me/home">返回首页</a>
  </section>
</t:layout>
