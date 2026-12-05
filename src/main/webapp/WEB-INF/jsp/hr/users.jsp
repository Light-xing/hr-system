<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<UserRow>）、departments（List<Department>）、deptId、keyword、issued（IssuedPassword，可空） --%>
<t:layout title="用户管理" nav="hr-users" pageId="users">
  <c:if test="${not empty issued}">
  <section class="card users__issued">
    <header class="card__header"><h2 class="card__title">临时口令</h2></header>
    <div class="card__body">
      <dl class="kv">
        <div class="kv__row"><dt>姓名</dt><dd><c:out value="${issued.name}"/></dd></div>
        <div class="kv__row"><dt>用户名</dt><dd><c:out value="${issued.username}"/></dd></div>
        <div class="kv__row">
          <dt>临时口令</dt>
          <dd>
            <code class="secret"><c:out value="${issued.tempPassword}"/></code>
            <button class="btn btn--ghost btn--sm" type="button" data-copy="${fn:escapeXml(issued.tempPassword)}">复制</button>
          </dd>
        </div>
      </dl>
    </div>
  </section>
  </c:if>

  <div class="page-head">
    <div class="page-head__actions">
      <a class="btn btn--primary" href="${ctx}/hr/users/new">新建用户</a>
    </div>
  </div>

  <form class="filters" method="get" action="${ctx}/hr/users">
    <label class="form__field">
      <span class="form__label">部门</span>
      <select class="select" name="deptId" data-autosubmit>
        <option value="">全部</option>
        <c:forEach var="d" items="${departments}">
        <option value="${d.id}" ${deptId eq d.id ? 'selected' : ''}><c:out value="${d.name}"/></option>
        </c:forEach>
      </select>
    </label>
    <label class="form__field">
      <span class="form__label">关键词</span>
      <input class="input" type="search" name="keyword" value="${fn:escapeXml(keyword)}">
    </label>
    <button class="btn btn--ghost btn--sm" type="submit">筛选</button>
  </form>

  <c:choose>
    <c:when test="${empty rows}"><t:empty kind="users"/></c:when>
    <c:otherwise>
    <div class="table-wrap">
      <table class="table" data-table="users">
        <thead>
          <tr>
            <th scope="col">工号</th>
            <th scope="col">姓名</th>
            <th scope="col">部门</th>
            <th scope="col">岗位</th>
            <th scope="col">职级</th>
            <th scope="col">用户名</th>
            <th scope="col">角色</th>
            <th scope="col">首次改密</th>
            <th scope="col">最近登录</th>
            <th scope="col">操作</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="row" items="${rows}">
          <tr>
            <td>${row.empNo}</td>
            <td><c:out value="${row.name}"/></td>
            <td><c:out value="${row.deptName}"/></td>
            <td><c:out value="${row.position}"/></td>
            <td><span class="badge badge--level"><c:out value="${row.levelCode}"/></span></td>
            <td><c:out value="${row.username}"/></td>
            <td><span class="badge badge--role" data-role="${row.role}"><c:out value="${row.role.label}"/></span></td>
            <td>
              <c:if test="${row.mustChangePwd}">
              <span class="badge badge--status" data-status="MUST_CHANGE">待改密</span>
              </c:if>
            </td>
            <td class="table__nowrap">${f:dt(row.lastLoginAt)}</td>
            <td class="table__actions">
              <a class="btn btn--ghost btn--sm" href="${ctx}/hr/users/view?empNo=${row.empNo}">档案</a>
              <c:if test="${row.empNo ne sessionScope.loginUser.empNo and row.role ne 'MANAGER'}">
              <form method="post" action="${ctx}/hr/users/reset" data-confirm="确认重置该用户的密码？">
                <t:csrf/>
                <input type="hidden" name="empNo" value="${row.empNo}">
                <button class="btn btn--ghost btn--sm" type="submit">重置密码</button>
              </form>
              </c:if>
            </td>
          </tr>
        </c:forEach>
        </tbody>
      </table>
    </div>
    </c:otherwise>
  </c:choose>
</t:layout>
