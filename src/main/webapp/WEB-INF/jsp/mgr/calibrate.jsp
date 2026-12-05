<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：cal（CalibrationView，含 pageJson） --%>
<t:layout title="绩效校准" nav="mgr-calibrate" pageId="calibrate">
  <jsp:attribute name="scripts">
    <script src="${ctx}/static/js/vendor/echarts.min.js"></script>
    <script type="module" src="${ctx}/static/js/pages/calibrate.js"></script>
  </jsp:attribute>
  <jsp:body>
    <script type="application/json" id="page-data">${cal.pageJson}</script>

    <c:set var="hasOpen" value="false"/>
    <c:forEach var="p" items="${cal.cycles}">
      <c:if test="${p.status eq 'OPEN'}"><c:set var="hasOpen" value="true"/></c:if>
    </c:forEach>

    <form class="filters" method="get" action="${ctx}/mgr/perf/calibrate">
      <select class="select" name="cycleId" data-autosubmit aria-label="周期">
        <c:forEach var="p" items="${cal.cycles}">
          <option value="${p.id}"${cal.cycle.id eq p.id ? ' selected' : ''}><c:out value="${p.name}"/> · ${p.status.label}</option>
        </c:forEach>
      </select>
      <select class="select" name="deptId" data-autosubmit aria-label="部门">
        <option value="">全部</option>
        <c:forEach var="d" items="${cal.departments}">
          <option value="${d.id}"${cal.deptId eq d.id ? ' selected' : ''}><c:out value="${d.name}"/></option>
        </c:forEach>
      </select>
    </form>

    <c:if test="${not empty cal.cycle}">
      <div class="page-head">
        <div class="page-head__actions">
          <c:choose>
            <c:when test="${cal.cycle.status eq 'OPEN'}">
              <form method="post" action="${ctx}/mgr/perf/calibrate">
                <t:csrf/>
                <input type="hidden" name="action" value="move">
                <input type="hidden" name="cycleId" value="${cal.cycle.id}">
                <input type="hidden" name="to" value="CALIBRATING">
                <%-- 周期里还没有任何业绩：开始校准后员工不能再追加，谁也定不了档 --%>
                <c:if test="${cal.achievementCount eq 0}">
                  <input type="hidden" name="confirm" value="1">
                </c:if>
                <button class="btn btn--primary" type="submit"${cal.achievementCount eq 0 ? ' data-confirm="本周期还没有任何业绩，开始校准后员工将不能再追加，确认开始？"' : ''}>开始校准</button>
              </form>
            </c:when>
            <c:when test="${cal.cycle.status eq 'CALIBRATING'}">
              <form method="post" action="${ctx}/mgr/perf/calibrate">
                <t:csrf/>
                <input type="hidden" name="action" value="move">
                <input type="hidden" name="cycleId" value="${cal.cycle.id}">
                <input type="hidden" name="to" value="CLOSED">
                <%-- 关闭不可逆：待 HR 确认的业绩会永远停在待确认，未定档的合格员工拿不到评级 --%>
                <c:set var="closeWarn" value=""/>
                <c:if test="${cal.pendingCount gt 0}">
                  <c:set var="closeWarn" value="${closeWarn}还有 ${cal.pendingCount} 条业绩待 HR 确认，关闭后将无法再处理。"/>
                </c:if>
                <c:if test="${cal.eligibleUnrated gt 0}">
                  <c:set var="closeWarn" value="${closeWarn}还有 ${cal.eligibleUnrated} 名员工有已确认业绩但未定档。"/>
                </c:if>
                <c:if test="${not empty closeWarn}">
                  <input type="hidden" name="confirm" value="1">
                </c:if>
                <c:choose>
                  <c:when test="${not empty closeWarn}">
                    <button class="btn btn--danger" type="submit" data-confirm="${closeWarn}确认关闭？">关闭周期</button>
                  </c:when>
                  <c:otherwise>
                    <button class="btn btn--danger" type="submit">关闭周期</button>
                  </c:otherwise>
                </c:choose>
              </form>
            </c:when>
            <c:when test="${cal.cycle.status eq 'CLOSED'}">
              <form method="post" action="${ctx}/mgr/perf/calibrate">
                <t:csrf/>
                <input type="hidden" name="action" value="bonusDrafts">
                <input type="hidden" name="cycleId" value="${cal.cycle.id}">
                <button class="btn btn--ghost" type="submit">生成奖金草稿</button>
              </form>
            </c:when>
          </c:choose>
        </div>
      </div>
    </c:if>

    <c:if test="${empty cal.cycle}">
      <section class="card card--narrow">
        <header class="card__header"><h2 class="card__title">新建周期</h2></header>
        <div class="card__body">
          <form class="form" method="post" action="${ctx}/mgr/perf/calibrate">
            <t:csrf/>
            <input type="hidden" name="action" value="newCycle">
            <div class="form__row">
              <label class="form__field">
                <span class="form__label">周期名称</span>
                <input class="input" type="text" name="name" maxlength="10" pattern="\d{4}H[12]" placeholder="2027H1" required>
              </label>
              <label class="form__field">
                <span class="form__label">开始日期</span>
                <input class="input" type="date" name="startDate" required>
              </label>
              <label class="form__field">
                <span class="form__label">结束日期</span>
                <input class="input" type="date" name="endDate" required>
              </label>
            </div>
            <div class="form__actions">
              <button class="btn btn--primary" type="submit">新建</button>
            </div>
          </form>
        </div>
      </section>
    </c:if>

    <c:if test="${not empty cal.cycle and not hasOpen}">
      <details class="cal__new">
        <summary>新建周期</summary>
        <form class="form" method="post" action="${ctx}/mgr/perf/calibrate">
          <t:csrf/>
          <input type="hidden" name="action" value="newCycle">
          <div class="form__row">
            <label class="form__field">
              <span class="form__label">周期名称</span>
              <input class="input" type="text" name="name" maxlength="10" pattern="\d{4}H[12]" placeholder="2027H1" required>
            </label>
            <label class="form__field">
              <span class="form__label">开始日期</span>
              <input class="input" type="date" name="startDate" required>
            </label>
            <label class="form__field">
              <span class="form__label">结束日期</span>
              <input class="input" type="date" name="endDate" required>
            </label>
          </div>
          <div class="form__actions">
            <button class="btn btn--primary" type="submit">新建</button>
          </div>
        </form>
      </details>
    </c:if>

    <c:if test="${not empty cal.cycle}">
      <form class="form cal__rate" method="post" action="${ctx}/mgr/perf/calibrate">
        <t:csrf/>
        <input type="hidden" name="action" value="rate">
        <input type="hidden" name="cycleId" value="${cal.cycle.id}">
        <input type="hidden" name="deptId" value="${cal.deptId}">

        <c:choose>
          <c:when test="${empty cal.rows}">
            <t:empty kind="calibrate"/>
          </c:when>
          <c:otherwise>
            <div class="table-wrap">
              <table class="table" data-table="calibrate">
                <thead>
                  <tr>
                    <th scope="col"><c:if test="${cal.editable}"><input type="checkbox" data-check-all="cal" aria-label="全选"></c:if></th>
                    <th scope="col">工号</th>
                    <th scope="col">姓名</th>
                    <th scope="col">部门</th>
                    <th scope="col">职级</th>
                    <th scope="col">已确认业绩</th>
                    <th scope="col">等级</th>
                  </tr>
                </thead>
                <tbody>
                  <c:forEach var="row" items="${cal.rows}">
                    <tr${row.rateable ? '' : ' class="is-disabled"'}>
                      <td>
                        <c:if test="${row.rateable}">
                          <input type="checkbox" data-check-item="cal" value="${row.empNo}" aria-label="选择 ${row.empNo}">
                        </c:if>
                      </td>
                      <td>${row.empNo}</td>
                      <td class="table__nowrap"><c:out value="${row.name}"/></td>
                      <td class="table__nowrap"><c:out value="${row.deptName}"/></td>
                      <td><span class="badge badge--level">${row.levelCode}</span></td>
                      <td>
                        <c:choose>
                          <c:when test="${not empty row.achievementSummary}">
                            <details>
                              <summary>${row.confirmedCount}</summary>
                              <div class="prose"><c:out value="${row.achievementSummary}"/></div>
                            </details>
                          </c:when>
                          <c:otherwise>${row.confirmedCount}</c:otherwise>
                        </c:choose>
                      </td>
                      <td>
                        <c:choose>
                          <c:when test="${row.rateable}">
                            <select class="select" name="grade_${row.empNo}" data-grade-select data-emp-no="${row.empNo}">
                              <option value="">—</option>
                              <c:forEach var="g" items="${cal.grades}">
                                <option value="${g.grade}" data-bucket="${g.bucket}"${row.grade eq g.grade ? ' selected' : ''}><c:out value="${g.grade}"/> <c:out value="${g.label}"/></option>
                              </c:forEach>
                            </select>
                          </c:when>
                          <c:otherwise>
                            <t:grade value="${row.grade}" label="${row.gradeLabel}"/>
                            <span class="cal__block"><c:out value="${row.blockReason}"/></span>
                          </c:otherwise>
                        </c:choose>
                      </td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>

        <c:if test="${cal.editable}">
          <div class="cal__batch">
            <select class="select" data-batch-grade aria-label="批量设档">
              <option value="">—</option>
              <c:forEach var="g" items="${cal.grades}">
                <option value="${g.grade}"><c:out value="${g.grade}"/> <c:out value="${g.label}"/></option>
              </c:forEach>
            </select>
            <button class="btn btn--ghost btn--sm" type="button" data-batch-apply>批量设档</button>
            <label class="form__field">
              <span class="form__label">校准说明</span>
              <textarea class="textarea" name="note" maxlength="300" data-calib-note></textarea>
            </label>
            <button class="btn btn--primary" type="submit">保存定档</button>
          </div>
        </c:if>
      </form>

      <div class="grid grid--2">
        <div class="cal__dist">
          <table class="table" data-table="distribution">
            <thead>
              <tr>
                <th scope="col">档位</th>
                <th scope="col" class="table__num">人数</th>
                <th scope="col" class="table__num">实际占比</th>
                <th scope="col" class="table__num">目标占比</th>
              </tr>
            </thead>
            <tbody>
              <tr data-bucket="HIGH"${cal.distribution.flagged['HIGH'] ? ' class="is-flagged"' : ''}>
                <td>高</td>
                <td class="table__num">${cal.distribution.counts['HIGH']}</td>
                <td class="table__num">${f:pct(cal.distribution.actual['HIGH'])}</td>
                <td class="table__num">${f:pct(cal.distribution.target['HIGH'])}</td>
              </tr>
              <tr data-bucket="MID"${cal.distribution.flagged['MID'] ? ' class="is-flagged"' : ''}>
                <td>中</td>
                <td class="table__num">${cal.distribution.counts['MID']}</td>
                <td class="table__num">${f:pct(cal.distribution.actual['MID'])}</td>
                <td class="table__num">${f:pct(cal.distribution.target['MID'])}</td>
              </tr>
              <tr data-bucket="LOW"${cal.distribution.flagged['LOW'] ? ' class="is-flagged"' : ''}>
                <td>低</td>
                <td class="table__num">${cal.distribution.counts['LOW']}</td>
                <td class="table__num">${f:pct(cal.distribution.actual['LOW'])}</td>
                <td class="table__num">${f:pct(cal.distribution.target['LOW'])}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="chart" data-chart="distribution"></div>
      </div>
    </c:if>
  </jsp:body>
</t:layout>
