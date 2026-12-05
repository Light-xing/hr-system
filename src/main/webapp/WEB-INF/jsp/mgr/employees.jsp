<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<EmployeeRow>）、departments（List<Department>）、deptId（Integer，可空）、keyword（String，可空） --%>
<t:layout title="员工档案" nav="mgr-employees" pageId="employees">
  <form class="filters" method="get" action="${ctx}/mgr/employees">
    <select class="select" name="deptId" data-autosubmit aria-label="部门">
      <option value="">全部</option>
      <c:forEach var="d" items="${departments}">
        <option value="${d.id}"${deptId eq d.id ? ' selected' : ''}><c:out value="${d.name}"/></option>
      </c:forEach>
    </select>
    <input class="input" type="search" name="keyword" value="${fn:escapeXml(keyword)}" aria-label="关键字">
    <button class="btn btn--primary" type="submit">查询</button>
  </form>
  <c:choose>
    <c:when test="${empty rows}"><t:empty kind="employees"/></c:when>
    <c:otherwise>
    <div class="table-wrap">
      <table class="table" data-table="employees">
        <thead>
          <tr>
            <th scope="col">工号</th>
            <th scope="col">姓名</th>
            <th scope="col">部门</th>
            <th scope="col">岗位</th>
            <th scope="col">职级</th>
            <th scope="col">入职日期</th>
            <th scope="col" class="table__actions">操作</th>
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
            <td class="table__nowrap">${row.hireDate}</td>
            <td class="table__actions">
              <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/employees/view?empNo=${row.empNo}">档案</a>
              <c:if test="${row.empNo != sessionScope.loginUser.empNo}">
              <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/salary/adjust?empNo=${row.empNo}">调薪</a>
              </c:if>
              <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/employees/timeline?empNo=${row.empNo}">时间轴</a>
              <c:if test="${row.empNo != sessionScope.loginUser.empNo}">
              <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/rewards?empNo=${row.empNo}">奖励</a>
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
