<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<CandidateRow>）、departments（List<Department>）、reviewCycle（PerfCycle，可空）、deptId（Integer，可空） --%>
<t:layout title="调薪决策台" nav="mgr-salary" pageId="salary-candidates">
  <c:choose>
    <c:when test="${empty reviewCycle}">
      <div class="alert alert--warning" role="status">暂无已关闭的绩效周期</div>
    </c:when>
    <c:otherwise>
      <div class="page-head">
        <h2 class="page-head__title"><c:out value="${reviewCycle.name}"/></h2>
      </div>
    </c:otherwise>
  </c:choose>

  <form class="filters" method="get" action="${ctx}/mgr/salary/adjust">
    <select class="select" name="deptId" data-autosubmit aria-label="部门">
      <option value="">全部</option>
      <c:forEach var="d" items="${departments}">
        <option value="${d.id}"${deptId eq d.id ? ' selected' : ''}><c:out value="${d.name}"/></option>
      </c:forEach>
    </select>
  </form>

  <c:choose>
    <c:when test="${empty rows}">
      <t:empty kind="salary-candidates"/>
    </c:when>
    <c:otherwise>
      <div class="table-wrap">
        <table class="table" data-table="salary-candidates">
          <thead>
            <tr>
              <th scope="col">工号</th>
              <th scope="col">姓名</th>
              <th scope="col">部门</th>
              <th scope="col">职级</th>
              <th scope="col" class="table__num">月薪</th>
              <th scope="col" class="table__num">CR</th>
              <th scope="col">本轮绩效</th>
              <th scope="col" class="table__num">建议涨幅</th>
              <th scope="col" class="table__actions">操作</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="row" items="${rows}">
              <tr>
                <td>${row.empNo}</td>
                <td><c:out value="${row.name}"/></td>
                <td><c:out value="${row.deptName}"/></td>
                <td><span class="badge badge--level">${row.levelCode}</span></td>
                <td class="table__num">${f:money(row.baseMonthly)}</td>
                <td class="table__num">${row.cr} <span class="badge badge--zone" data-zone="${row.crZone}">${row.crZone.label}</span></td>
                <td><t:grade value="${row.grade}" label="${row.gradeLabel}"/></td>
                <td class="table__num">
                  <c:choose>
                    <c:when test="${empty row.suggestMin}">—</c:when>
                    <c:otherwise>${f:pct(row.suggestMin)}～${f:pct(row.suggestMax)}</c:otherwise>
                  </c:choose>
                </td>
                <td class="table__actions">
                  <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/salary/adjust?empNo=${row.empNo}">调薪</a>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</t:layout>
