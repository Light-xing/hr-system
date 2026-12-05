<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：desk（DeskView）、draft（AdjustCmd，可空）、error（String，可空） --%>
<t:layout title="调薪决策台" nav="mgr-salary" pageId="salary-desk">
  <jsp:attribute name="scripts">
    <script type="module" src="${ctx}/static/js/pages/salary-desk.js"></script>
  </jsp:attribute>
  <jsp:body>
    <script type="application/json" id="page-data">${desk.pageJson}</script>

    <section class="card desk__summary">
      <header class="card__header">
        <h2 class="card__title"><c:out value="${desk.employee.name}"/>（${desk.employee.empNo}）</h2>
        <span class="desk__tenure">入职 <c:out value="${desk.tenureText}"/></span>
      </header>
      <div class="card__body">
        <dl class="kv">
          <div class="kv__row"><dt>部门</dt><dd><c:out value="${desk.deptName}"/></dd></div>
          <div class="kv__row"><dt>岗位</dt><dd><c:out value="${desk.employee.position}"/></dd></div>
          <div class="kv__row"><dt>职级</dt><dd><span class="badge badge--level">${desk.level.code}</span></dd></div>
        </dl>
      </div>
    </section>

    <div class="grid grid--4">
      <div class="stat">
        <span class="stat__label">当前月薪</span>
        <span class="stat__value">${f:money(desk.salary.baseMonthly)}</span>
      </div>
      <div class="stat">
        <span class="stat__label">CR</span>
        <span class="stat__value">${desk.cr} <span class="badge badge--zone" data-zone="${desk.crZone}">${desk.crZone.label}</span></span>
      </div>
      <div class="stat">
        <span class="stat__label">本轮绩效</span>
        <c:choose>
          <c:when test="${not empty desk.rating}">
            <span class="stat__value"><c:out value="${desk.reviewCycle.name}"/> <t:grade value="${desk.rating.grade}" label="${desk.gradeLabel}"/></span>
            <span class="stat__meta"><c:out value="${desk.gradeLabel}"/></span>
          </c:when>
          <c:otherwise><span class="stat__value">—</span></c:otherwise>
        </c:choose>
      </div>
      <div class="stat">
        <span class="stat__label">建议涨幅</span>
        <c:choose>
          <c:when test="${not empty desk.suggestion}">
            <span class="stat__value">${f:pct(desk.suggestion.minPct)}～${f:pct(desk.suggestion.maxPct)}</span>
          </c:when>
          <c:otherwise><span class="stat__value">—</span></c:otherwise>
        </c:choose>
      </div>
    </div>

    <c:if test="${not desk.canSubmit}">
      <div class="alert alert--warning" role="status"><c:out value="${desk.blockReason}"/></div>
    </c:if>

    <div class="band-bar" data-min="${desk.level.salaryMin}" data-mid="${desk.level.salaryMid}" data-max="${desk.level.salaryMax}" data-current="${desk.salary.baseMonthly}">
      <span class="band-bar__label">${f:num(desk.level.salaryMin)}</span>
      <div class="band-bar__track">
        <span class="band-bar__mid"></span>
        <span class="band-bar__marker band-bar__marker--current"></span>
        <span class="band-bar__marker band-bar__marker--new"></span>
      </div>
      <span class="band-bar__label">${f:num(desk.level.salaryMax)}</span>
    </div>

    <c:set var="initBase" value="${empty draft.newBase ? desk.salary.baseMonthly : draft.newBase}"/>
    <c:set var="selectedLevel" value="${empty draft.newLevel ? desk.level.code : draft.newLevel}"/>

    <c:if test="${not empty error}">
      <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
    </c:if>

    <form class="form desk__form" method="post" action="${ctx}/mgr/salary/adjust">
      <t:csrf/>
      <input type="hidden" name="empNo" value="${desk.employee.empNo}">
      <input type="hidden" name="version" value="${desk.salary.version}">

      <input type="range" class="desk__slider" data-desk-slider min="${desk.salary.baseMonthly}" max="${desk.level.salaryMax}" step="100" value="${initBase}" aria-label="新月薪">

      <div class="form__row">
        <label class="form__field">
          <span class="form__label">新月薪</span>
          <input class="input" type="number" name="newBase" data-desk-base min="${desk.salary.baseMonthly}" step="100" required value="${initBase}">
        </label>
        <label class="form__field">
          <span class="form__label">职级</span>
          <select class="select" name="newLevel" data-desk-level>
            <c:forEach var="lv" items="${desk.levels}">
              <option value="${lv.code}" data-min="${lv.salaryMin}" data-mid="${lv.salaryMid}" data-max="${lv.salaryMax}" data-rank="${lv.rankOrder}"${selectedLevel eq lv.code ? ' selected' : ''}><c:out value="${lv.code}"/></option>
            </c:forEach>
          </select>
        </label>
      </div>

      <div class="form__row desk__result">
        <label class="form__field">
          <span class="form__label">涨幅</span>
          <output data-desk-out="pct"></output>
        </label>
        <output data-desk-out="hit"></output>
        <label class="form__field">
          <span class="form__label">调整后 CR</span>
          <output data-desk-out="cr"></output>
        </label>
      </div>

      <c:if test="${not empty desk.budget}">
        <div class="desk__budget">
          <div class="progress" data-total="${desk.budget.totalAmount}" data-used="${desk.budget.usedAmount}">
            <span class="progress__bar"></span>
            <span class="progress__bar progress__bar--pending"></span>
          </div>
          <output data-desk-out="budget"></output>
        </div>
      </c:if>

      <label class="form__field">
        <span class="form__label">调薪理由</span>
        <textarea class="textarea" name="reason" maxlength="200" data-desk-reason><c:out value="${draft.reason}"/></textarea>
      </label>

      <ul id="desk-violations" class="desk__violations" aria-live="polite"></ul>

      <div class="form__actions">
        <button class="btn btn--primary" type="submit" data-desk-submit${desk.canSubmit ? '' : ' disabled'}>提交调薪</button>
      </div>
    </form>

    <button type="button" class="btn btn--ghost collapse__toggle" data-collapse-toggle aria-expanded="false" aria-controls="desk-more" data-label-closed="展开全部（4 项）" data-label-open="收起">展开全部（4 项）</button>
    <section id="desk-more" class="collapse" inert>
      <div class="collapse__inner">
        <div class="grid grid--2">

          <section class="card">
            <header class="card__header"><h2 class="card__title">历史调薪记录</h2></header>
            <div class="card__body">
              <c:choose>
                <c:when test="${empty desk.history}">
                  <t:empty kind="salary-history"/>
                </c:when>
                <c:otherwise>
                  <div class="table-wrap">
                    <table class="table" data-table="salary-history">
                      <thead>
                        <tr>
                          <th scope="col">生效日</th>
                          <th scope="col">类型</th>
                          <th scope="col" class="table__num">月薪</th>
                          <th scope="col">职级</th>
                          <th scope="col" class="table__num">涨幅</th>
                          <th scope="col" class="table__text">理由</th>
                        </tr>
                      </thead>
                      <tbody>
                        <c:forEach var="h" items="${desk.history}">
                          <tr>
                            <td class="table__nowrap">${h.effectiveDate}</td>
                            <td>${h.changeType.label}</td>
                            <td class="table__num">
                              <c:choose>
                                <c:when test="${empty h.oldBase}">${f:money(h.newBase)}</c:when>
                                <c:otherwise>${f:money(h.oldBase)} → ${f:money(h.newBase)}</c:otherwise>
                              </c:choose>
                            </td>
                            <td>
                              <c:choose>
                                <c:when test="${h.oldLevel eq h.newLevel}">${h.newLevel}</c:when>
                                <c:otherwise>${h.oldLevel} → ${h.newLevel}</c:otherwise>
                              </c:choose>
                            </td>
                            <td class="table__num">${f:pct(h.raisePct)}</td>
                            <td class="table__text"><c:out value="${h.reason}"/></td>
                          </tr>
                        </c:forEach>
                      </tbody>
                    </table>
                  </div>
                </c:otherwise>
              </c:choose>
            </div>
          </section>

          <section class="card">
            <header class="card__header"><h2 class="card__title">职级带宽明细</h2></header>
            <div class="card__body">
              <div class="table-wrap">
                <table class="table" data-table="job-levels">
                  <thead>
                    <tr>
                      <th scope="col">职级</th>
                      <th scope="col">称谓</th>
                      <th scope="col" class="table__num">下限</th>
                      <th scope="col" class="table__num">中位</th>
                      <th scope="col" class="table__num">上限</th>
                    </tr>
                  </thead>
                  <tbody>
                    <c:forEach var="lv" items="${desk.levels}">
                      <tr${lv.code eq desk.level.code ? ' class="is-current"' : ''}>
                        <td>${lv.code}</td>
                        <td><c:out value="${lv.title}"/></td>
                        <td class="table__num">${f:num(lv.salaryMin)}</td>
                        <td class="table__num">${f:num(lv.salaryMid)}</td>
                        <td class="table__num">${f:num(lv.salaryMax)}</td>
                      </tr>
                    </c:forEach>
                  </tbody>
                </table>
              </div>
            </div>
          </section>

          <section class="card">
            <header class="card__header"><h2 class="card__title">总包构成</h2></header>
            <div class="card__body">
              <c:choose>
                <c:when test="${empty desk.packageSummary.composition}">
                  <t:empty kind="package-composition"/>
                </c:when>
                <c:otherwise>
                  <div class="table-wrap">
                    <table class="table" data-table="package-composition">
                      <thead>
                        <tr>
                          <th scope="col">项目</th>
                          <th scope="col" class="table__num">金额</th>
                        </tr>
                      </thead>
                      <tbody>
                        <c:forEach var="item" items="${desk.packageSummary.composition}">
                          <tr>
                            <td><c:out value="${item.name}"/></td>
                            <td class="table__num">${f:money(item.amount)}</td>
                          </tr>
                        </c:forEach>
                      </tbody>
                      <tfoot>
                        <tr>
                          <td>合计</td>
                          <td class="table__num">${f:money(desk.packageSummary.total)}</td>
                        </tr>
                      </tfoot>
                    </table>
                  </div>
                </c:otherwise>
              </c:choose>
            </div>
          </section>

          <section class="card">
            <header class="card__header"><h2 class="card__title">近 4 期绩效与已确认业绩</h2></header>
            <div class="card__body">
              <c:choose>
                <c:when test="${empty desk.recentRatings}">
                  <t:empty kind="recent-ratings"/>
                </c:when>
                <c:otherwise>
                  <div class="table-wrap">
                    <table class="table" data-table="recent-ratings">
                      <thead>
                        <tr>
                          <th scope="col">周期</th>
                          <th scope="col">等级</th>
                          <th scope="col">含义</th>
                          <th scope="col" class="table__num">已确认业绩</th>
                        </tr>
                      </thead>
                      <tbody>
                        <c:forEach var="r" items="${desk.recentRatings}">
                          <tr>
                            <td><c:out value="${r.cycleName}"/></td>
                            <td><t:grade value="${r.grade}" label="${r.gradeLabel}"/></td>
                            <td><c:out value="${r.gradeLabel}"/></td>
                            <td class="table__num">${r.confirmedCount}</td>
                          </tr>
                        </c:forEach>
                      </tbody>
                    </table>
                  </div>
                </c:otherwise>
              </c:choose>
            </div>
          </section>

        </div>
      </div>
    </section>
  </jsp:body>
</t:layout>
