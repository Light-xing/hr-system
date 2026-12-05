<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：events（List<TimelineEvent>）、badges（List<Badge>）、subject（Employee）、self（boolean） --%>
<c:choose>
  <c:when test="${self}"><c:set var="pageTitle" value="成长时间轴"/><c:set var="navKey" value="timeline"/></c:when>
  <c:otherwise><c:set var="pageTitle" value="${subject.name} 的成长时间轴"/><c:set var="navKey" value="mgr-employees"/></c:otherwise>
</c:choose>
<t:layout title="${pageTitle}" nav="${navKey}" pageId="timeline">
  <jsp:attribute name="scripts">
    <script type="module" src="${ctx}/static/js/pages/timeline.js"></script>
  </jsp:attribute>
  <jsp:body>
    <section class="card">
      <div class="card__body">
        <div class="page-head">
          <div>
            <h2 class="page-head__title"><c:out value="${subject.name}"/></h2>
            <div class="page-head__meta">
              <span>工号 ${subject.empNo}</span>
              <span>入职日期 ${subject.hireDate}</span>
            </div>
          </div>
        </div>
        <div class="grid grid--3">
          <c:forEach var="b" items="${badges}">
            <div class="medal${b.lit ? ' is-lit' : ''}" data-key="${b.key}">
              <span class="medal__name"><c:out value="${b.name}"/></span>
              <span class="medal__meta"><c:choose><c:when test="${b.lit}">${b.date}</c:when><c:otherwise>还差 ${b.daysLeft} 天</c:otherwise></c:choose></span>
            </div>
          </c:forEach>
        </div>
      </div>
    </section>
    <%@ include file="/WEB-INF/jsp/shared/timeline-list.jspf" %>
  </jsp:body>
</t:layout>
