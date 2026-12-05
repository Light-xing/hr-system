<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<PayItemRow>，无月薪字段）、departments、deptId、keyword --%>
<t:layout title="薪酬构成" nav="hr-pay-items" pageId="pay-items">
  <form class="filters" method="get" action="${ctx}/hr/pay-items">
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
    <c:when test="${empty rows}"><t:empty kind="pay-items"/></c:when>
    <c:otherwise>
    <div class="table-wrap">
      <table class="table" data-table="pay-items">
        <thead>
          <tr>
            <th scope="col">工号</th>
            <th scope="col">姓名</th>
            <th scope="col">部门</th>
            <th scope="col">岗位</th>
            <th scope="col">职级</th>
            <th scope="col">补贴</th>
            <th scope="col">N 薪</th>
            <th scope="col">更新时间</th>
            <th scope="col">操作</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="row" items="${rows}">
          <c:choose>
            <c:when test="${row.empNo eq sessionScope.loginUser.empNo}">
            <tr>
              <td>${row.empNo}</td>
              <td><c:out value="${row.name}"/></td>
              <td><c:out value="${row.deptName}"/></td>
              <td><c:out value="${row.position}"/></td>
              <td><span class="badge badge--level"><c:out value="${row.levelCode}"/></span></td>
              <td class="table__num">${f:money(row.allowance)}</td>
              <td class="table__num">${row.monthsPerYear}</td>
              <td class="table__nowrap">${f:dt(row.updatedAt)}</td>
              <td class="table__actions"></td>
            </tr>
            </c:when>
            <c:otherwise>
            <tr>
              <td>${row.empNo}</td>
              <td><c:out value="${row.name}"/></td>
              <td><c:out value="${row.deptName}"/></td>
              <td><c:out value="${row.position}"/></td>
              <td><span class="badge badge--level"><c:out value="${row.levelCode}"/></span></td>
              <td class="table__num">
                <input form="pay-${row.empNo}" class="input" type="number" name="allowance"
                       min="0" step="100" required value="${row.allowance}" aria-label="补贴">
              </td>
              <td class="table__num">
                <input form="pay-${row.empNo}" class="input" type="number" name="monthsPerYear"
                       min="12" max="18" step="0.5" required value="${row.monthsPerYear}" aria-label="N 薪">
              </td>
              <td class="table__nowrap">${f:dt(row.updatedAt)}</td>
              <td class="table__actions">
                <form id="pay-${row.empNo}" class="pay-items__form" method="post" action="${ctx}/hr/pay-items">
                  <t:csrf/>
                  <input type="hidden" name="empNo" value="${row.empNo}">
                  <input type="hidden" name="version" value="${row.version}">
                  <c:if test="${not empty deptId}"><input type="hidden" name="deptId" value="${deptId}"></c:if>
                  <c:if test="${not empty keyword}"><input type="hidden" name="keyword" value="${fn:escapeXml(keyword)}"></c:if>
                  <input class="input pay-items__reason" type="text" name="reason" maxlength="200" required aria-label="调整原因">
                  <button class="btn btn--primary btn--sm" type="submit">保存</button>
                </form>
              </td>
            </tr>
            </c:otherwise>
          </c:choose>
        </c:forEach>
        </tbody>
      </table>
    </div>
    </c:otherwise>
  </c:choose>
</t:layout>
