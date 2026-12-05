<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：done（ResignedRow） --%>
<t:layout title="离职办理完成" nav="hr-offboard" pageId="offboard-done">
  <section class="card offboard-done__summary">
    <header class="card__header"><h2 class="card__title">离职摘要</h2></header>
    <div class="card__body">
      <dl class="kv">
        <div class="kv__row"><dt>姓名</dt><dd><c:out value="${done.name}"/></dd></div>
        <div class="kv__row"><dt>工号</dt><dd>${done.empNo}</dd></div>
        <div class="kv__row"><dt>岗位</dt><dd><c:out value="${done.position}"/></dd></div>
        <div class="kv__row"><dt>类型</dt><dd><c:out value="${done.type.label}"/></dd></div>
        <div class="kv__row"><dt>最后工作日</dt><dd>${done.lastDay}</dd></div>
        <div class="kv__row"><dt>补偿合计</dt><dd>${f:money(done.compensation)}</dd></div>
        <div class="kv__row"><dt>证明编号</dt><dd><c:out value="${done.certNo}"/></dd></div>
      </dl>
      <div class="offboard-done__actions">
        <a class="btn btn--primary" href="${ctx}/hr/offboard/cert.pdf">下载离职证明</a>
        <a class="btn btn--ghost" href="${ctx}/hr/offboard">返回离职办理</a>
      </div>
    </div>
  </section>
</t:layout>
