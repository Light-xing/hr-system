<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：pkg（PackageView，本人年度总包视图） --%>
<t:layout title="我的总包" nav="package" pageId="package">
  <jsp:attribute name="scripts">
    <script src="${ctx}/static/js/vendor/echarts.min.js"></script>
    <script type="module" src="${ctx}/static/js/pages/package.js"></script>
  </jsp:attribute>
  <jsp:body>
    <div class="package" data-endpoint="${ctx}/me/package/data">
      <section class="card">
        <header class="card__header"><h2 class="card__title">${pkg.year} 年度预计总包</h2></header>
        <div class="card__body">
          <div class="stat package__total"><div class="stat__value">${f:money(pkg.total)}</div></div>
          <div class="table-wrap">
            <table class="table" data-table="composition">
              <thead>
                <tr><th scope="col">构成项</th><th scope="col" class="table__num">金额</th></tr>
              </thead>
              <tbody>
              <c:forEach var="item" items="${pkg.composition}">
                <tr>
                  <td><c:out value="${item.name}"/></td>
                  <td class="table__num">${f:money(item.amount)}</td>
                </tr>
              </c:forEach>
              </tbody>
            </table>
          </div>
        </div>
      </section>
      <div class="chart" data-chart="composition"></div>

      <section class="card">
        <header class="card__header"><h2 class="card__title">股票归属</h2></header>
        <c:choose>
          <c:when test="${empty pkg.vesting}">
            <t:empty kind="stock"/>
          </c:when>
          <c:otherwise>
          <div class="table-wrap">
            <table class="table" data-table="vesting">
              <thead>
                <tr>
                  <th scope="col">授予日</th>
                  <th scope="col">期数</th>
                  <th scope="col">归属日</th>
                  <th scope="col" class="table__num">股数</th>
                  <th scope="col">状态</th>
                  <th scope="col" class="table__num">价值</th>
                </tr>
              </thead>
              <tbody>
              <c:forEach var="ev" items="${pkg.vesting}">
                <tr>
                  <td class="table__nowrap">${ev.grantDate}</td>
                  <td>${ev.seq}</td>
                  <td class="table__nowrap">${ev.vestDate}</td>
                  <td class="table__num">${ev.shares}</td>
                  <td><span class="badge badge--status" data-status="${ev.status}"><c:choose><c:when test="${ev.status eq 'VESTED'}">已归属</c:when><c:when test="${ev.status eq 'FORFEITED'}">已作废</c:when><c:otherwise>待归属</c:otherwise></c:choose></span></td>
                  <td class="table__num">${f:money(ev.value)}</td>
                </tr>
              </c:forEach>
              </tbody>
            </table>
          </div>
          <div class="chart" data-chart="vesting"></div>
          </c:otherwise>
        </c:choose>
      </section>

      <section class="card">
        <header class="card__header"><h2 class="card__title">历年总包</h2></header>
        <div class="table-wrap">
          <table class="table" data-table="yearly">
            <thead>
              <tr><th scope="col">年份</th><th scope="col" class="table__num">总包</th></tr>
            </thead>
            <tbody>
            <c:forEach var="y" items="${pkg.yearly}">
              <tr>
                <td>${y.year}</td>
                <td class="table__num">${f:money(y.total)}<c:if test="${y.estimated}"> <span class="badge" data-status="ESTIMATED">预计</span></c:if></td>
              </tr>
            </c:forEach>
            </tbody>
          </table>
        </div>
        <div class="chart" data-chart="yearly"></div>
      </section>
    </div>
  </jsp:body>
</t:layout>
