<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：candidates（List<EmployeeRow>）、types（ResignType[]）、rehires（Rehire[]）、today、selected、form（OffboardCmd，可空）、error（String，可空） --%>
<t:layout title="离职办理" nav="hr-offboard" pageId="offboard">
  <jsp:attribute name="scripts">
    <script type="module" src="${ctx}/static/js/pages/offboard.js"></script>
  </jsp:attribute>
  <jsp:body>
    <c:if test="${not empty error}">
    <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
    </c:if>

    <ol class="steps">
      <li class="steps__item is-current">选择员工</li>
      <li class="steps__item">离职信息</li>
      <li class="steps__item">预览补偿</li>
      <li class="steps__item">确认办理</li>
    </ol>

    <form class="form" method="post" action="${ctx}/hr/offboard">
      <t:csrf/>
      <label class="form__field">
        <span class="form__label">员工</span>
        <select class="select" name="empNo" required>
          <option value="" disabled hidden
                  ${empty selected and (empty form or form.empNo eq 0) ? 'selected' : ''}></option>
          <c:forEach var="c" items="${candidates}">
          <option value="${c.empNo}"
                  ${(not empty selected and selected eq c.empNo) or (not empty form and form.empNo eq c.empNo) ? 'selected' : ''}><c:out value="${c.name}"/>（${c.empNo}）· <c:out value="${c.deptName}"/></option>
          </c:forEach>
        </select>
      </label>

      <label class="form__field">
        <span class="form__label">离职类型</span>
        <select class="select" name="type" required>
          <option value="" disabled hidden ${empty form.type ? 'selected' : ''}></option>
          <c:forEach var="rt" items="${types}">
          <option value="${rt}" data-basis="${fn:escapeXml(rt.basis)}" data-multiplier="${rt.multiplier}"
                  data-notice-pay="${rt.noticePay}" ${form.type eq rt ? 'selected' : ''}><c:out value="${rt.label}"/></option>
          </c:forEach>
        </select>
      </label>

      <label class="form__field">
        <span class="form__label">最后工作日</span>
        <input class="input" type="date" name="lastDay" max="${today}" required value="${form.lastDay}">
      </label>

      <fieldset class="form__field">
        <legend class="form__label">可否回聘</legend>
        <c:forEach var="rh" items="${rehires}">
        <label>
          <input type="radio" name="rehire" value="${rh}"
                 ${(empty form.rehire ? rh eq 'TBD' : form.rehire eq rh) ? 'checked' : ''}>
          <c:out value="${rh.label}"/>
        </label>
        </c:forEach>
      </fieldset>

      <label class="form__field">
        <span class="form__label">离职原因</span>
        <textarea class="textarea" name="reason" maxlength="300"><c:out value="${form.reason}"/></textarea>
      </label>

      <div class="form__actions">
        <button class="btn btn--ghost" type="button" data-preview data-preview-url="${ctx}/hr/offboard/preview">预览补偿</button>
      </div>

      <section id="severance-preview" class="card offboard__preview" hidden>
        <header class="card__header"><h2 class="card__title">补偿预览</h2></header>
        <div class="card__body">
          <dl class="kv">
            <div class="kv__row"><dt>工龄 N</dt><dd data-field="serviceN"></dd></div>
            <div class="kv__row"><dt>平均月工资</dt><dd data-field="avgMonthly"></dd></div>
            <div class="kv__row"><dt>封顶</dt><dd data-field="capped"></dd></div>
            <div class="kv__row"><dt>倍数</dt><dd data-field="multiplier"></dd></div>
            <div class="kv__row"><dt>代通知金</dt><dd data-field="noticePay"></dd></div>
            <div class="kv__row"><dt>合计</dt><dd data-field="compensation"></dd></div>
          </dl>
          <ol class="offboard__steps" data-field="steps"></ol>
        </div>
      </section>

      <div class="form__actions">
        <label>
          <input type="checkbox" name="confirmed" value="1">
          已核对
        </label>
        <button class="btn btn--danger" type="submit" data-requires-preview>确认办理</button>
      </div>
    </form>
  </jsp:body>
</t:layout>
