<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rv（ResignedView）、view（ProfileView，供 shared/profile-readonly.jspf 使用） --%>
<t:layout title="离职详情" nav="mgr-resigned" pageId="resigned-view">
  <div class="grid grid--2">
    <section class="card">
      <header class="card__header"><h2 class="card__title">离职信息</h2></header>
      <div class="card__body">
        <dl class="kv">
          <div class="kv__row"><dt>离职类型</dt><dd><c:out value="${rv.resignation.type.label}"/> · <c:out value="${rv.resignation.type.basis}"/></dd></div>
          <div class="kv__row"><dt>最后工作日</dt><dd>${rv.resignation.lastDay}</dd></div>
          <div class="kv__row"><dt>可否回聘</dt><dd><span class="badge badge--status" data-status="${rv.resignation.rehire}">${rv.resignation.rehire.label}</span></dd></div>
          <div class="kv__row"><dt>离职原因</dt><dd class="resigned__reason prose"><c:out value="${rv.resignation.reason}"/></dd></div>
          <div class="kv__row"><dt>经办人</dt><dd><c:out value="${rv.handledByName}"/></dd></div>
          <div class="kv__row"><dt>办理时间</dt><dd>${f:dt(rv.resignation.createdAt)}</dd></div>
          <div class="kv__row"><dt>证明编号</dt><dd>${rv.resignation.certNo}</dd></div>
        </dl>
      </div>
      <div class="card__footer">
        <a class="btn btn--primary btn--sm" href="${ctx}/mgr/resigned/cert.pdf?id=${rv.resignation.id}">下载证明</a>
      </div>
    </section>

    <section class="card">
      <header class="card__header"><h2 class="card__title">补偿明细</h2></header>
      <div class="card__body">
        <dl class="kv">
          <div class="kv__row"><dt>工龄 N</dt><dd>${f:num(rv.resignation.serviceN)}</dd></div>
          <div class="kv__row"><dt>平均月工资</dt><dd>${f:money(rv.resignation.avgMonthly)}</dd></div>
          <div class="kv__row"><dt>计算基数</dt><dd>${f:money(rv.resignation.baseUsed)}<c:if test="${rv.resignation.capped}"> <span class="badge badge--status" data-status="CAPPED">封顶</span></c:if></dd></div>
          <div class="kv__row"><dt>倍数</dt><dd>${rv.resignation.multiplier}</dd></div>
          <div class="kv__row"><dt>代通知金</dt><dd>${f:money(rv.resignation.noticePay)}</dd></div>
          <div class="kv__row"><dt>合计</dt><dd>${f:money(rv.resignation.compensation)}</dd></div>
        </dl>
        <ol class="resigned__steps">
          <c:forEach var="s" items="${rv.steps}">
            <li class="resigned__step"><c:out value="${s}"/></li>
          </c:forEach>
        </ol>
      </div>
    </section>
  </div>

  <%@ include file="/WEB-INF/jsp/shared/profile-readonly.jspf" %>
</t:layout>
