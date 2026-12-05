<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：emp（Employee）、tenureText（String）、badges（List<Badge>）、myPending（int）、
     latestRating（RatingHistoryRow，可空）；HR 另有 reviewPending（int）；
     管理者另有 currentCycle（PerfCycle，可空）、draftCount（int） --%>
<t:layout title="首页" nav="home" pageId="home">
  <section class="card">
    <header class="card__header"><h2 class="card__title"><c:out value="${emp.name}"/></h2></header>
    <div class="card__body">
      <dl class="kv">
        <div class="kv__row"><dt>部门</dt><dd><c:out value="${sessionScope.loginUser.deptName}"/></dd></div>
        <div class="kv__row"><dt>岗位</dt><dd><c:out value="${emp.position}"/></dd></div>
        <div class="kv__row"><dt>入职日期</dt><dd>${emp.hireDate} · <c:out value="${tenureText}"/></dd></div>
      </dl>
    </div>
  </section>

  <div class="grid grid--3">
    <c:forEach var="b" items="${badges}">
    <div class="medal${b.lit ? ' is-lit' : ''}" data-key="${b.key}">
      <span class="medal__name"><c:out value="${b.name}"/></span>
      <span class="medal__meta">
        <c:choose>
          <c:when test="${b.lit}">${b.date}</c:when>
          <c:otherwise>还差 ${b.daysLeft} 天</c:otherwise>
        </c:choose>
      </span>
    </div>
    </c:forEach>
  </div>

  <div class="grid grid--2">
    <a class="stat stat--link" href="${ctx}/me/achievements">
      <span class="stat__label">我的待确认业绩</span>
      <span class="stat__value">${myPending}</span>
    </a>
    <c:if test="${not empty latestRating}">
    <div class="stat">
      <span class="stat__label">最近一期绩效</span>
      <span class="stat__value"><t:grade value="${latestRating.grade}" label="${latestRating.gradeLabel}"/></span>
      <span class="stat__meta"><c:out value="${latestRating.cycleName}"/></span>
    </div>
    </c:if>
    <c:if test="${sessionScope.loginUser.hr}">
    <a class="stat stat--link" href="${ctx}/hr/achievements">
      <span class="stat__label">待我确认</span>
      <span class="stat__value">${reviewPending}</span>
    </a>
    </c:if>
    <c:if test="${sessionScope.loginUser.manager}">
      <c:if test="${not empty currentCycle}">
      <a class="stat stat--link" href="${ctx}/mgr/perf/calibrate">
        <span class="stat__label">当前周期</span>
        <span class="stat__value"><c:out value="${currentCycle.name}"/></span>
        <span class="stat__meta"><span class="badge badge--status" data-status="${currentCycle.status}">${currentCycle.status.label}</span></span>
      </a>
      </c:if>
      <a class="stat stat--link" href="${ctx}/mgr/rewards">
        <span class="stat__label">待确认奖金草稿</span>
        <span class="stat__value">${draftCount}</span>
      </a>
    </c:if>
  </div>
</t:layout>
