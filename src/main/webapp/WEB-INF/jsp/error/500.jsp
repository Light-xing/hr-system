<%@ page contentType="text/html;charset=UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="系统繁忙" pageId="error">
  <section class="error-page" data-status="500">
    <p class="error-page__code">500</p>
    <p class="error-page__msg"><c:out value="${empty errorMessage ? '系统繁忙，请稍后再试' : errorMessage}"/></p>
    <a class="btn btn--primary" href="${ctx}/me/home">返回首页</a>
  </section>
</t:layout>
