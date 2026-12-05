<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<WorkHistory>）、emp（Employee）、error（String，可空）、
     draft（WorkHistory，仅 POST 回填） --%>
<t:layout title="曾经就职" nav="history" pageId="history">
  <c:set var="historyRows" value="${rows}"/>
  <%@ include file="/WEB-INF/jsp/shared/history-table.jspf" %>

  <section class="card card--narrow">
    <header class="card__header"><h2 class="card__title">追加就职经历</h2></header>
    <c:if test="${not empty error}">
    <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
    </c:if>
    <form class="form" method="post" action="${ctx}/me/history" data-confirm="提交后不可修改，确认追加？">
      <t:csrf/>
      <label class="form__field">
        <span class="form__label">公司名称</span>
        <input class="input" name="company" value="${fn:escapeXml(draft.company)}" maxlength="100" required>
      </label>
      <label class="form__field">
        <span class="form__label">职位</span>
        <input class="input" name="position" value="${fn:escapeXml(draft.position)}" maxlength="50" required>
      </label>
      <div class="form__row">
        <label class="form__field">
          <span class="form__label">开始日期</span>
          <input class="input" type="date" name="startDate" value="${draft.startDate}" required>
        </label>
        <label class="form__field">
          <span class="form__label">结束日期</span>
          <input class="input" type="date" name="endDate" value="${draft.endDate}" max="${emp.hireDate}" required>
        </label>
      </div>
      <label class="form__field">
        <span class="form__label">工作描述</span>
        <textarea class="textarea" name="description" maxlength="500" rows="4"><c:out value="${draft.description}"/></textarea>
      </label>
      <div class="form__actions">
        <button class="btn btn--primary" type="submit">追加</button>
      </div>
    </form>
  </section>
</t:layout>
