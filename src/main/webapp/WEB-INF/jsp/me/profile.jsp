<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：view（ProfileView）、genders（Gender[]）、educations（Education[]）、sections（Set<String>）、
     error（String，可空）、form（ProfileForm，仅 POST 回填） --%>
<t:layout title="个人信息" nav="profile" pageId="profile">
  <c:set var="pe" value="${view.employee}"/>
  <c:set var="curName" value="${not empty form ? form.name : pe.name}"/>
  <c:set var="curGender" value="${not empty form ? form.gender : pe.gender}"/>
  <c:set var="curBirthDate" value="${not empty form ? form.birthDate : pe.birthDate}"/>
  <c:set var="curNativePlace" value="${not empty form ? form.nativePlace : pe.nativePlace}"/>
  <c:set var="curEducation" value="${not empty form ? form.education : pe.education}"/>
  <c:set var="curSchool" value="${not empty form ? form.school : pe.school}"/>
  <c:set var="curMajor" value="${not empty form ? form.major : pe.major}"/>

  <section class="card">
    <header class="card__header"><h2 class="card__title">组织信息</h2></header>
    <dl class="kv">
      <div class="kv__row"><dt>工号</dt><dd>${pe.empNo}</dd></div>
      <div class="kv__row"><dt>部门</dt><dd><c:out value="${view.deptName}"/></dd></div>
      <div class="kv__row"><dt>岗位</dt><dd><c:out value="${pe.position}"/></dd></div>
      <div class="kv__row"><dt>职级</dt><dd>
        <c:choose>
          <c:when test="${not empty view.level}"><span class="badge badge--level"><c:out value="${view.level.code}"/></span> <c:out value="${view.level.title}"/></c:when>
          <c:otherwise><span class="badge badge--level"><c:out value="${pe.levelCode}"/></span></c:otherwise>
        </c:choose>
      </dd></div>
      <div class="kv__row"><dt>入职日期</dt><dd>${pe.hireDate}</dd></div>
    </dl>
  </section>

  <section class="card">
    <header class="card__header"><h2 class="card__title">一般信息</h2></header>
    <c:if test="${not empty error}">
    <div class="alert alert--error" role="alert"><c:out value="${error}"/></div>
    </c:if>
    <c:if test="${not pe.infoLocked}">
    <div class="alert alert--warning" role="status">以下 7 项首次提交后将永久锁定</div>
    </c:if>
    <form class="form" method="post" action="${ctx}/me/profile"<c:if test="${not pe.infoLocked}"> data-confirm="提交后姓名、性别、出生日期、籍贯、最高学历、毕业院校、专业将永久锁定，确认提交？"</c:if>>
      <t:csrf/>
      <c:choose>
        <c:when test="${pe.infoLocked}">
        <dl class="kv">
          <div class="kv__row"><dt>姓名</dt><dd><c:out value="${pe.name}"/><span class="lock-mark" aria-label="已锁定"></span></dd></div>
          <div class="kv__row"><dt>性别</dt><dd>${pe.gender.label}<span class="lock-mark" aria-label="已锁定"></span></dd></div>
          <div class="kv__row"><dt>出生日期</dt><dd>${pe.birthDate}<span class="lock-mark" aria-label="已锁定"></span></dd></div>
          <div class="kv__row"><dt>籍贯</dt><dd><c:out value="${pe.nativePlace}"/><span class="lock-mark" aria-label="已锁定"></span></dd></div>
          <div class="kv__row"><dt>最高学历</dt><dd>${pe.education.label}<span class="lock-mark" aria-label="已锁定"></span></dd></div>
          <div class="kv__row"><dt>毕业院校</dt><dd><c:out value="${pe.school}"/><span class="lock-mark" aria-label="已锁定"></span></dd></div>
          <div class="kv__row"><dt>专业</dt><dd><c:out value="${pe.major}"/><span class="lock-mark" aria-label="已锁定"></span></dd></div>
        </dl>
        </c:when>
        <c:otherwise>
        <fieldset data-lock-group>
          <label class="form__field">
            <span class="form__label">姓名</span>
            <input class="input" name="name" value="${fn:escapeXml(curName)}" maxlength="30" required>
          </label>
          <label class="form__field">
            <span class="form__label">性别</span>
            <select class="select" name="gender" required>
              <option value="" disabled${empty curGender ? ' selected' : ''} hidden></option>
              <c:forEach var="g" items="${genders}">
              <option value="${g}"${curGender eq g ? ' selected' : ''}><c:out value="${g.label}"/></option>
              </c:forEach>
            </select>
          </label>
          <label class="form__field">
            <span class="form__label">出生日期</span>
            <input class="input" type="date" name="birthDate" value="${curBirthDate}" required>
          </label>
          <label class="form__field">
            <span class="form__label">籍贯</span>
            <input class="input" name="nativePlace" value="${fn:escapeXml(curNativePlace)}" maxlength="50" required>
          </label>
          <label class="form__field">
            <span class="form__label">最高学历</span>
            <select class="select" name="education" required>
              <option value="" disabled${empty curEducation ? ' selected' : ''} hidden></option>
              <c:forEach var="e" items="${educations}">
              <option value="${e}"${curEducation eq e ? ' selected' : ''}><c:out value="${e.label}"/></option>
              </c:forEach>
            </select>
          </label>
          <label class="form__field">
            <span class="form__label">毕业院校</span>
            <input class="input" name="school" value="${fn:escapeXml(curSchool)}" maxlength="60" required>
          </label>
          <label class="form__field">
            <span class="form__label">专业</span>
            <input class="input" name="major" value="${fn:escapeXml(curMajor)}" maxlength="60" required>
          </label>
        </fieldset>
        </c:otherwise>
      </c:choose>
      <div class="form__row">
        <label class="form__field">
          <span class="form__label">手机</span>
          <input class="input" type="tel" name="phone" value="${fn:escapeXml(not empty form ? form.phone : pe.phone)}" maxlength="20" pattern="[0-9+\- ]{5,20}">
        </label>
        <label class="form__field">
          <span class="form__label">邮箱</span>
          <input class="input" type="email" name="email" value="${fn:escapeXml(not empty form ? form.email : pe.email)}" maxlength="100">
        </label>
      </div>
      <label class="form__field">
        <span class="form__label">住址</span>
        <input class="input" name="address" value="${fn:escapeXml(not empty form ? form.address : pe.address)}" maxlength="200">
      </label>
      <div class="form__row">
        <label class="form__field">
          <span class="form__label">紧急联系人</span>
          <input class="input" name="emergencyContact" value="${fn:escapeXml(not empty form ? form.emergencyContact : pe.emergencyContact)}" maxlength="30">
        </label>
        <label class="form__field">
          <span class="form__label">紧急联系电话</span>
          <input class="input" type="tel" name="emergencyPhone" value="${fn:escapeXml(not empty form ? form.emergencyPhone : pe.emergencyPhone)}" maxlength="20" pattern="[0-9+\- ]{5,20}">
        </label>
      </div>
      <label class="form__field">
        <span class="form__label">自我介绍</span>
        <textarea class="textarea" name="selfIntro" maxlength="1000" rows="5"><c:out value="${not empty form ? form.selfIntro : pe.selfIntro}"/></textarea>
      </label>
      <div class="form__actions">
        <button class="btn btn--primary" type="submit">保存</button>
      </div>
    </form>
  </section>

  <section class="card">
    <header class="card__header"><h2 class="card__title">简历导出</h2></header>
    <form class="form" method="get" action="${ctx}/me/resume.pdf">
      <input type="hidden" name="custom" value="1">
      <div class="form__row">
        <label class="form__field"><input type="checkbox" name="s" value="history" checked> <span class="form__label">曾经就职经历</span></label>
        <label class="form__field"><input type="checkbox" name="s" value="achievements" checked> <span class="form__label">业绩记录</span></label>
        <label class="form__field"><input type="checkbox" name="s" value="salary" checked> <span class="form__label">薪酬</span></label>
        <label class="form__field"><input type="checkbox" name="s" value="perf" checked> <span class="form__label">绩效</span></label>
        <label class="form__field"><input type="checkbox" name="s" value="rewards" checked> <span class="form__label">奖励</span></label>
      </div>
      <div class="form__actions">
        <button class="btn btn--primary" type="submit">下载简历</button>
      </div>
    </form>
  </section>
</t:layout>
