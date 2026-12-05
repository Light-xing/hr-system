<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：drafts（List<RewardRow>）、history（List<RewardRow>）、employees（List<EmployeeRow>）、
     cycles（List<PerfCycle>）、stockPrice（BigDecimal）、selectedEmpNo（Integer，可空）、
     cycleId（Integer，可空）、today（LocalDate） --%>
<t:layout title="特别奖励" nav="mgr-rewards" pageId="rewards">
  <jsp:attribute name="scripts">
    <script type="module" src="${ctx}/static/js/pages/rewards.js"></script>
  </jsp:attribute>
  <jsp:body>
    <div class="tabs" data-tabs${not empty selectedEmpNo ? ' data-tab-default="cash"' : ''}>
      <div class="tabs__list" role="tablist">
        <button type="button" class="tabs__tab is-active" role="tab" data-tab="drafts" aria-selected="true">奖金草稿</button>
        <button type="button" class="tabs__tab" role="tab" data-tab="cash" aria-selected="false">现金奖励</button>
        <button type="button" class="tabs__tab" role="tab" data-tab="stock" aria-selected="false">股票授予</button>
        <button type="button" class="tabs__tab" role="tab" data-tab="history" aria-selected="false">发放记录</button>
      </div>

      <section class="tabs__panel" role="tabpanel" data-tab-panel="drafts">
        <form class="filters" method="get" action="${ctx}/mgr/rewards">
          <select class="select" name="cycleId" data-autosubmit aria-label="来源周期">
            <option value="">全部</option>
            <c:forEach var="c" items="${cycles}">
              <option value="${c.id}"${cycleId eq c.id ? ' selected' : ''}><c:out value="${c.name}"/></option>
            </c:forEach>
          </select>
          <c:if test="${not empty selectedEmpNo}">
            <input type="hidden" name="empNo" value="${selectedEmpNo}">
          </c:if>
        </form>
        <c:choose>
          <c:when test="${empty drafts}"><t:empty kind="rewards-drafts"/></c:when>
          <c:otherwise>
          <div class="table-wrap">
            <table class="table" data-table="reward-drafts">
              <thead>
                <tr>
                  <th scope="col">员工</th>
                  <th scope="col">部门</th>
                  <th scope="col">来源周期</th>
                  <th scope="col" class="table__num">建议额</th>
                  <th scope="col">本次金额</th>
                  <th scope="col">作废</th>
                  <th scope="col">理由</th>
                </tr>
              </thead>
              <tbody>
              <c:forEach var="r" items="${drafts}">
                <tr>
                  <td><c:out value="${r.name}"/> <span class="rewards__empno">${r.empNo}</span></td>
                  <td><c:out value="${r.deptName}"/></td>
                  <td><c:out value="${r.sourceCycleName}"/></td>
                  <td class="table__num">${f:money(r.suggestedAmount)}</td>
                  <td>
                    <form class="rewards__cell-form" method="post" action="${ctx}/mgr/rewards">
                      <t:csrf/>
                      <input type="hidden" name="action" value="confirm">
                      <input type="hidden" name="id" value="${r.id}">
                      <c:if test="${not empty selectedEmpNo}">
                        <input type="hidden" name="back_empNo" value="${selectedEmpNo}">
                      </c:if>
                      <input class="input" type="number" name="amount" min="0.01" step="0.01"
                             value="${r.amount}" data-suggested="${r.amount}" aria-label="本次金额">
                      <button class="btn btn--primary btn--sm" type="submit">确认</button>
                    </form>
                  </td>
                  <td>
                    <form class="rewards__cell-form" method="post" action="${ctx}/mgr/rewards"
                          data-confirm="确认作废这条草稿？">
                      <t:csrf/>
                      <input type="hidden" name="action" value="cancel">
                      <input type="hidden" name="id" value="${r.id}">
                      <c:if test="${not empty selectedEmpNo}">
                        <input type="hidden" name="back_empNo" value="${selectedEmpNo}">
                      </c:if>
                      <button class="btn btn--danger btn--sm" type="submit">作废</button>
                    </form>
                  </td>
                  <td class="table__text"><c:out value="${r.reason}"/></td>
                </tr>
              </c:forEach>
              </tbody>
            </table>
          </div>
          </c:otherwise>
        </c:choose>
      </section>

      <section class="tabs__panel" role="tabpanel" data-tab-panel="cash">
        <section class="card card--narrow">
          <form class="form" method="post" action="${ctx}/mgr/rewards">
            <t:csrf/>
            <input type="hidden" name="action" value="cash">
            <c:if test="${not empty selectedEmpNo}">
              <input type="hidden" name="back_empNo" value="${selectedEmpNo}">
            </c:if>
            <label class="form__field">
              <span class="form__label">员工</span>
              <select class="select" name="empNo" required>
                <c:forEach var="e" items="${employees}">
                  <option value="${e.empNo}"${selectedEmpNo eq e.empNo ? ' selected' : ''}><c:out value="${e.name}"/>（${e.empNo}）· <c:out value="${e.deptName}"/></option>
                </c:forEach>
              </select>
            </label>
            <label class="form__field">
              <span class="form__label">金额</span>
              <input class="input" type="number" name="amount" min="0.01" step="0.01" required>
            </label>
            <label class="form__field">
              <span class="form__label">理由</span>
              <textarea class="textarea" name="reason" maxlength="200" rows="4" required></textarea>
            </label>
            <div class="form__actions">
              <button class="btn btn--primary" type="submit">发放</button>
            </div>
          </form>
        </section>
      </section>

      <section class="tabs__panel" role="tabpanel" data-tab-panel="stock">
        <section class="card card--narrow">
          <form class="form" method="post" action="${ctx}/mgr/rewards">
            <t:csrf/>
            <input type="hidden" name="action" value="stock">
            <c:if test="${not empty selectedEmpNo}">
              <input type="hidden" name="back_empNo" value="${selectedEmpNo}">
            </c:if>
            <label class="form__field">
              <span class="form__label">员工</span>
              <select class="select" name="empNo" required>
                <c:forEach var="e" items="${employees}">
                  <option value="${e.empNo}"${selectedEmpNo eq e.empNo ? ' selected' : ''}><c:out value="${e.name}"/>（${e.empNo}）· <c:out value="${e.deptName}"/></option>
                </c:forEach>
              </select>
            </label>
            <label class="form__field">
              <span class="form__label">股数</span>
              <input class="input" type="number" name="shares" min="1" step="1" required>
            </label>
            <label class="form__field">
              <span class="form__label">授予价</span>
              <input class="input" type="number" name="pricePerShare" min="0.01" step="0.01" value="${stockPrice}" required>
            </label>
            <label class="form__field">
              <span class="form__label">授予日</span>
              <input class="input" type="date" name="grantDate" value="${today}" max="${today}" required>
            </label>
            <label class="form__field">
              <span class="form__label">理由</span>
              <textarea class="textarea" name="reason" maxlength="200" rows="4" required></textarea>
            </label>
            <div class="form__field">
              <span class="form__label">授予价值</span>
              <output class="rewards__stock-value" data-stock-value></output>
            </div>
            <div class="form__actions">
              <button class="btn btn--primary" type="submit">授予</button>
            </div>
          </form>
        </section>
      </section>

      <section class="tabs__panel" role="tabpanel" data-tab-panel="history">
        <c:choose>
          <c:when test="${empty history}"><t:empty kind="rewards-history"/></c:when>
          <c:otherwise>
          <div class="table-wrap">
            <table class="table" data-table="reward-history">
              <thead>
                <tr>
                  <th scope="col">发放时间</th>
                  <th scope="col">员工</th>
                  <th scope="col">类型</th>
                  <th scope="col" class="table__num">金额</th>
                  <th scope="col">状态</th>
                  <th scope="col">来源周期</th>
                  <th scope="col">理由</th>
                  <th scope="col">发放人</th>
                </tr>
              </thead>
              <tbody>
              <c:forEach var="r" items="${history}">
                <tr>
                  <td class="table__nowrap">${f:dt(r.grantedAt)}</td>
                  <td><c:out value="${r.name}"/> <span class="rewards__empno">${r.empNo}</span></td>
                  <td><span class="badge badge--type" data-type="${r.type}">${r.type.label}</span></td>
                  <td class="table__num">
                    <c:choose>
                      <c:when test="${r.type eq 'STOCK'}">${r.shares} 股 · ${f:money(r.amount)}</c:when>
                      <c:otherwise>${f:money(r.amount)}</c:otherwise>
                    </c:choose>
                  </td>
                  <td><span class="badge badge--status" data-status="${r.status}">${r.status.label}</span></td>
                  <td><c:out value="${r.sourceCycleName}"/></td>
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
  </jsp:body>
</t:layout>
