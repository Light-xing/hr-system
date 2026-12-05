<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：forced（boolean，首次登录或被重置后强制改密）、error（String，可空） --%>
<t:layout title="修改密码" nav="password" pageId="password">
  <section class="card card--narrow">
    <c:if test="${forced}">
    <div class="alert alert--warning" role="status">请先设置新密码</div>
    </c:if>
    <c:if test="${not empty error}">
    <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
    </c:if>
    <form class="form" method="post" action="${ctx}/me/password" autocomplete="off">
      <t:csrf/>
      <label class="form__field">
        <span class="form__label">原密码</span>
        <input class="input" type="password" name="oldPassword" maxlength="64" required autocomplete="current-password">
      </label>
      <label class="form__field">
        <span class="form__label">新密码</span>
        <input class="input" type="password" name="newPassword" minlength="8" maxlength="64" required
               pattern="(?=.*[A-Za-z])(?=.*\d).{8,64}" autocomplete="new-password">
      </label>
      <label class="form__field">
        <span class="form__label">确认新密码</span>
        <input class="input" type="password" name="confirmPassword" minlength="8" maxlength="64" required autocomplete="new-password">
      </label>
      <div class="form__actions">
        <button class="btn btn--primary" type="submit">保存</button>
      </div>
    </form>
  </section>
</t:layout>
