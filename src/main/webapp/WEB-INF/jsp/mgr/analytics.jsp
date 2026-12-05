<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：employees（List<EmployeeRow>，已按部门排序）、departments（List<Department>）、
     max（int，最多可选人数，来自 AnalyticsService.MAX_PICK） --%>
<t:layout title="数据分析" nav="mgr-analytics" pageId="analytics">
  <jsp:attribute name="scripts">
    <script src="${ctx}/static/js/vendor/echarts.min.js"></script>
    <script type="module" src="${ctx}/static/js/pages/analytics.js"></script>
  </jsp:attribute>
  <jsp:body>
    <div class="analytics" data-endpoint="${ctx}/mgr/analytics/data" data-desk-url="${ctx}/mgr/salary/adjust?empNo=">
      <form class="analytics__picker" data-max="${max}">
        <c:forEach var="d" items="${departments}">
          <fieldset class="analytics__group">
            <legend class="analytics__legend"><c:out value="${d.name}"/></legend>
            <c:forEach var="e" items="${employees}">
              <c:if test="${e.deptId eq d.id}">
                <label class="analytics__person">
                  <input type="checkbox" name="empNos" value="${e.empNo}" data-pick>
                  <span><c:out value="${e.name}"/> · <c:out value="${e.levelCode}"/></span>
                </label>
              </c:if>
            </c:forEach>
          </fieldset>
        </c:forEach>
      </form>

      <div class="analytics__charts">
        <div class="analytics__empty" data-empty-for="charts">
          <t:empty kind="analytics"/>
        </div>
        <section class="card">
          <header class="card__header"><h2 class="card__title">薪资比例</h2></header>
          <div class="card__body">
            <div class="chart" data-chart="salaryShare"></div>
          </div>
        </section>
        <section class="card">
          <header class="card__header"><h2 class="card__title">薪资构成</h2></header>
          <div class="card__body">
            <div class="chart" data-chart="composition"></div>
          </div>
        </section>
        <section class="card">
          <header class="card__header"><h2 class="card__title">薪资曲线</h2></header>
          <div class="card__body">
            <div class="chart" data-chart="salaryCurves"></div>
          </div>
        </section>
        <section class="card">
          <header class="card__header"><h2 class="card__title">绩效曲线</h2></header>
          <div class="card__body">
            <div class="chart" data-chart="perfCurves"></div>
          </div>
        </section>
        <section class="card">
          <header class="card__header"><h2 class="card__title">业绩曲线</h2></header>
          <div class="card__body">
            <div class="chart" data-chart="achievementCounts"></div>
          </div>
        </section>
      </div>
    </div>
  </jsp:body>
</t:layout>
