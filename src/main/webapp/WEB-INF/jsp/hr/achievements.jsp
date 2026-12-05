<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<PendingAchievementRow>）、departments、cycles（List<PerfCycle>）、deptId、cycleId --%>
<t:layout title="业绩确认" nav="hr-achievements" pageId="review">
  <jsp:attribute name="scripts">
    <script type="module" src="${ctx}/static/js/pages/review.js"></script>
  </jsp:attribute>
  <jsp:body>
  <form class="filters" method="get" action="${ctx}/hr/achievements">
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
      <span class="form__label">周期</span>
      <select class="select" name="cycleId" data-autosubmit>
        <option value="">全部</option>
        <c:forEach var="cy" items="${cycles}">
        <option value="${cy.id}" ${cycleId eq cy.id ? 'selected' : ''}><c:out value="${cy.name}"/></option>
        </c:forEach>
      </select>
    </label>
  </form>

  <form class="review__form" method="post" action="${ctx}/hr/achievements">
    <t:csrf/>
    <c:if test="${not empty deptId}"><input type="hidden" name="deptId" value="${deptId}"></c:if>
    <c:if test="${not empty cycleId}"><input type="hidden" name="cycleId" value="${cycleId}"></c:if>

    <c:choose>
      <c:when test="${empty rows}"><t:empty kind="achievements"/></c:when>
      <c:otherwise>
      <div class="table-wrap">
        <table class="table" data-table="review">
          <thead>
            <tr>
              <th scope="col"><input type="checkbox" data-check-all="review" aria-label="全选"></th>
              <th scope="col">工号</th>
              <th scope="col">姓名</th>
              <th scope="col">部门</th>
              <th scope="col">周期</th>
              <th scope="col">标题</th>
              <th scope="col">内容</th>
              <th scope="col">提交时间</th>
            </tr>
          </thead>
          <tbody>
          <c:forEach var="row" items="${rows}">
            <tr>
              <td><input type="checkbox" name="ids" value="${row.id}" data-check-item="review" aria-label="选择"></td>
              <td>${row.empNo}</td>
              <td><c:out value="${row.name}"/></td>
              <td><c:out value="${row.deptName}"/></td>
              <td><c:out value="${row.cycleName}"/></td>
              <td><c:out value="${row.title}"/></td>
              <td class="table__text">
                <details>
                  <summary>展开</summary>
                  <div class="prose"><c:out value="${row.detail}"/></div>
                </details>
              </td>
              <td class="table__nowrap">${f:dt(row.createdAt)}</td>
            </tr>
          </c:forEach>
          </tbody>
        </table>
      </div>

      <div class="review__bar">
        <label class="form__field review__comment">
          <span class="form__label">审核意见</span>
          <textarea class="textarea" name="comment" maxlength="200"></textarea>
        </label>
        <span data-check-count="review">0</span>
        <button class="btn btn--primary" type="submit" name="action" value="approve" data-needs-check="review">确认所选</button>
        <button class="btn btn--danger" type="submit" name="action" value="reject" data-needs-check="review" data-require-comment>驳回所选</button>
      </div>
      </c:otherwise>
    </c:choose>
  </form>
  </jsp:body>
</t:layout>
