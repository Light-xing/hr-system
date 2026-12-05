<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：view（ProfileView）、achievements（List<Achievement>）、cycleNames（Map<Integer,String>）、
     ratings（List<RatingHistoryRow>）、pkg（PackageView）、salaryHistory（List<SalaryChange>）、
     rewards（List<RewardRow>）、self（boolean）。整页只读，没有任何编辑入口。 --%>
<t:layout title="员工档案" nav="mgr-employees" pageId="employee-view">
  <div class="page-head">
    <div>
      <h2 class="page-head__title"><c:out value="${view.employee.name}"/></h2>
      <div class="page-head__meta">
        <span>工号 ${view.employee.empNo}</span>
        <span><c:out value="${view.deptName}"/></span>
      </div>
    </div>
    <div class="page-head__actions">
      <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/employees/timeline?empNo=${view.employee.empNo}">成长时间轴</a>
    </div>
  </div>

  <div class="tabs" data-tabs>
    <div class="tabs__list" role="tablist">
      <button type="button" class="tabs__tab is-active" role="tab" data-tab="profile" aria-selected="true">档案</button>
      <button type="button" class="tabs__tab" role="tab" data-tab="achievements" aria-selected="false">业绩</button>
      <button type="button" class="tabs__tab" role="tab" data-tab="perf" aria-selected="false">绩效</button>
      <button type="button" class="tabs__tab" role="tab" data-tab="salary" aria-selected="false">薪资</button>
      <button type="button" class="tabs__tab" role="tab" data-tab="rewards" aria-selected="false">奖励</button>
    </div>

    <section class="tabs__panel" role="tabpanel" data-tab-panel="profile">
      <%@ include file="/WEB-INF/jsp/shared/profile-readonly.jspf" %>
    </section>

    <section class="tabs__panel" role="tabpanel" data-tab-panel="achievements">
      <c:choose>
        <c:when test="${empty achievements}"><t:empty kind="achievements"/></c:when>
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
            <c:forEach var="a" items="${achievements}">
              <tr>
                <td><c:out value="${cycleNames[a.cycleId]}"/></td>
                <td><c:out value="${a.title}"/></td>
                <td class="table__text"><c:out value="${a.detail}"/></td>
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
    </section>

    <section class="tabs__panel" role="tabpanel" data-tab-panel="perf">
      <c:choose>
        <c:when test="${empty ratings}"><t:empty kind="perf"/></c:when>
        <c:otherwise>
        <div class="table-wrap">
          <table class="table" data-table="ratings">
            <thead>
              <tr>
                <th scope="col">周期</th>
                <th scope="col">等级</th>
                <th scope="col">含义</th>
                <th scope="col">校准说明</th>
              </tr>
            </thead>
            <tbody>
            <c:forEach var="r" items="${ratings}">
              <tr>
                <td>${r.cycleName}</td>
                <td><t:grade value="${r.grade}" label="${r.gradeLabel}"/></td>
                <td><c:out value="${r.gradeLabel}"/></td>
                <td class="table__text"><c:out value="${r.calibNote}"/></td>
              </tr>
            </c:forEach>
            </tbody>
          </table>
        </div>
        </c:otherwise>
      </c:choose>
      <c:if test="${not self}">
      <div class="employee-view__panel-actions">
        <a class="btn btn--primary btn--sm" href="${ctx}/mgr/rewards?empNo=${view.employee.empNo}">特别奖励</a>
      </div>
      </c:if>
    </section>

    <section class="tabs__panel" role="tabpanel" data-tab-panel="salary">
      <dl class="kv">
        <div class="kv__row"><dt>月薪</dt><dd>${f:money(pkg.baseMonthly)}</dd></div>
        <div class="kv__row"><dt>补贴</dt><dd>${f:money(pkg.allowance)}</dd></div>
        <div class="kv__row"><dt>N 薪</dt><dd>${f:num(pkg.monthsPerYear)}</dd></div>
        <div class="kv__row"><dt>年度预计总包</dt><dd>${f:money(pkg.total)}</dd></div>
      </dl>
      <div class="table-wrap">
        <table class="table" data-table="package-composition">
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
      <c:choose>
        <c:when test="${empty salaryHistory}"><t:empty kind="salary"/></c:when>
        <c:otherwise>
        <div class="table-wrap">
          <table class="table" data-table="salary-history">
            <thead>
              <tr>
                <th scope="col">生效日</th>
                <th scope="col">类型</th>
                <th scope="col" class="table__num">月薪（旧→新）</th>
                <th scope="col">职级（旧→新）</th>
                <th scope="col" class="table__num">涨幅</th>
                <th scope="col">理由</th>
              </tr>
            </thead>
            <tbody>
            <c:forEach var="h" items="${salaryHistory}">
              <tr>
                <td class="table__nowrap">${h.effectiveDate}</td>
                <td>${h.changeType.label}</td>
                <td class="table__num">${f:money(h.oldBase)} → ${f:money(h.newBase)}</td>
                <td><c:out value="${h.oldLevel}"/> → <c:out value="${h.newLevel}"/></td>
                <td class="table__num">${f:pct(h.raisePct)}</td>
                <td class="table__text"><c:out value="${h.reason}"/></td>
              </tr>
            </c:forEach>
            </tbody>
          </table>
        </div>
        </c:otherwise>
      </c:choose>
      <c:if test="${not self}">
      <div class="employee-view__panel-actions">
        <a class="btn btn--primary btn--sm" href="${ctx}/mgr/salary/adjust?empNo=${view.employee.empNo}">调薪</a>
      </div>
      </c:if>
    </section>

    <section class="tabs__panel" role="tabpanel" data-tab-panel="rewards">
      <c:choose>
        <c:when test="${empty rewards}"><t:empty kind="rewards"/></c:when>
        <c:otherwise>
        <div class="table-wrap">
          <table class="table" data-table="rewards">
            <thead>
              <tr>
                <th scope="col">发放时间</th>
                <th scope="col">类型</th>
                <th scope="col" class="table__num">金额或股数</th>
                <th scope="col">状态</th>
                <th scope="col">理由</th>
                <th scope="col">发放人</th>
              </tr>
            </thead>
            <tbody>
            <c:forEach var="r" items="${rewards}">
              <tr>
                <td class="table__nowrap">${f:dt(r.grantedAt)}</td>
                <td>${r.type.label}</td>
                <td class="table__num">
                  <c:choose>
                    <c:when test="${r.type eq 'STOCK'}">${r.shares} 股</c:when>
                    <c:otherwise>${f:money(r.amount)}</c:otherwise>
                  </c:choose>
                </td>
                <td><span class="badge badge--status" data-status="${r.status}">${r.status.label}</span></td>
                <td class="table__text"><c:out value="${r.reason}"/></td>
                <td><c:out value="${r.grantedByName}"/></td>
              </tr>
            </c:forEach>
            </tbody>
          </table>
        </div>
        </c:otherwise>
      </c:choose>
    </section>
  </div>
</t:layout>
