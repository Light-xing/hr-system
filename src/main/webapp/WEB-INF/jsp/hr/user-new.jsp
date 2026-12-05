<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：departments、levels（List<JobLevel>）、roles（List<Role>）、today、form（CreateUserCmd，可空）、error（String，可空） --%>
<t:layout title="新建用户" nav="hr-users" pageId="user-new">
  <jsp:attribute name="scripts">
    <script type="module" src="${ctx}/static/js/pages/user-new.js"></script>
  </jsp:attribute>
  <jsp:body>
  <c:if test="${not empty error}">
  <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
  </c:if>
  <section class="card card--narrow">
    <form class="form" method="post" action="${ctx}/hr/users/new" autocomplete="off">
      <t:csrf/>
      <label class="form__field">
        <span class="form__label">姓名</span>
        <input class="input" type="text" name="name" maxlength="30" required value="${fn:escapeXml(form.name)}">
      </label>
      <label class="form__field">
        <span class="form__label">部门</span>
        <select class="select" name="deptId" required>
          <c:forEach var="d" items="${departments}">
          <option value="${d.id}" ${form.deptId eq d.id ? 'selected' : ''}><c:out value="${d.name}"/></option>
          </c:forEach>
        </select>
      </label>
      <label class="form__field">
        <span class="form__label">岗位</span>
        <input class="input" type="text" name="position" maxlength="50" required value="${fn:escapeXml(form.position)}">
      </label>
      <label class="form__field">
        <span class="form__label">职级</span>
        <select class="select" name="levelCode" required>
          <c:forEach var="lv" items="${levels}">
          <option value="${lv.code}" data-min="${lv.salaryMin}" data-max="${lv.salaryMax}"
                  ${form.levelCode eq lv.code ? 'selected' : ''}><c:out value="${lv.code}"/> <c:out value="${lv.title}"/></option>
          </c:forEach>
        </select>
      </label>
      <label class="form__field">
        <span class="form__label">角色</span>
        <select class="select" name="role" required>
          <c:forEach var="r" items="${roles}">
          <option value="${r}" ${form.role eq r ? 'selected' : ''}><c:out value="${r.label}"/></option>
          </c:forEach>
        </select>
      </label>
      <label class="form__field">
        <span class="form__label">用户名</span>
        <input class="input" type="text" name="username" maxlength="30" required autocomplete="off" value="${fn:escapeXml(form.username)}">
      </label>
      <label class="form__field">
        <span class="form__label">入职日期</span>
        <input class="input" type="date" name="hireDate" max="${today}" required value="${form.hireDate}">
      </label>
      <label class="form__field">
        <span class="form__label">初始月薪</span>
        <input class="input" type="number" name="baseMonthly" min="0" step="100" required value="${form.baseMonthly}">
      </label>
      <div class="form__row">
        <label class="form__field">
          <span class="form__label">补贴</span>
          <input class="input" type="number" name="allowance" min="0" step="100" value="${empty form.allowance ? 0 : form.allowance}">
        </label>
        <label class="form__field">
          <span class="form__label">N 薪</span>
          <input class="input" type="number" name="monthsPerYear" min="12" max="18" step="0.5" value="${empty form.monthsPerYear ? 13 : form.monthsPerYear}">
        </label>
      </div>
      <div class="form__actions">
        <button class="btn btn--primary" type="submit">创建</button>
      </div>
    </form>
  </section>
  </jsp:body>
</t:layout>
