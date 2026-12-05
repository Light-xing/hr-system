<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<Achievement>）、cycleNames（Map<Integer,String>）、openCycle（PerfCycle，可空）、
     error（String，可空）、draftTitle（String，仅 POST 回填）、draftDetail（String，仅 POST 回填） --%>
<t:layout title="我的业绩" nav="achievements" pageId="achievements">
  <c:if test="${not empty error}">
  <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
  </c:if>

  <c:if test="${not empty openCycle}">
  <section class="card card--narrow">
    <header class="card__header"><h2 class="card__title">追加业绩 · <c:out value="${openCycle.name}"/></h2></header>
    <form class="form" method="post" action="${ctx}/me/achievements">
      <t:csrf/>
      <label class="form__field">
        <span class="form__label">标题</span>
        <input class="input" name="title" value="${fn:escapeXml(draftTitle)}" maxlength="100" required>
      </label>
      <label class="form__field">
        <span class="form__label">内容</span>
        <textarea class="textarea" name="detail" maxlength="2000" rows="6" required><c:out value="${draftDetail}"/></textarea>
      </label>
      <div class="form__actions">
        <button class="btn btn--primary" type="submit">提交</button>
      </div>
    </form>
  </section>
  </c:if>

  <c:choose>
    <c:when test="${empty rows}"><t:empty kind="achievement"/></c:when>
    <c:otherwise>
    <div class="table-wrap">
      <table class="table" data-table="achievements">
        <thead>
          <tr>
            <th scope="col">周期</th>
            <th scope="col">标题</th>
            <th scope="col">内容</th>
            <th scope="col">状态</th>
            <th scope="col">审核意见</th>
            <th scope="col">提交时间</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="a" items="${rows}">
          <tr>
            <td class="table__nowrap"><c:out value="${cycleNames[a.cycleId]}"/></td>
            <td><c:out value="${a.title}"/></td>
            <td class="table__text">
              <details>
                <summary>展开</summary>
                <div class="prose"><c:out value="${a.detail}"/></div>
              </details>
            </td>
            <td><span class="badge badge--status" data-status="${a.status}">${a.status.label}</span></td>
            <td class="table__text"><c:out value="${a.reviewComment}"/></td>
            <td class="table__nowrap">${f:dt(a.createdAt)}</td>
          </tr>
        </c:forEach>
        </tbody>
      </table>
    </div>
    </c:otherwise>
  </c:choose>
</t:layout>
