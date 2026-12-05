<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="f" uri="urn:hr:fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：rows（List<ResignedRow>）、types（ResignType[]）、rehires（Rehire[]）、
     type（ResignType，可空）、rehire（Rehire，可空） --%>
<t:layout title="离职员工库" nav="mgr-resigned" pageId="resigned">
  <form class="filters" method="get" action="${ctx}/mgr/resigned">
    <select class="select" name="type" data-autosubmit aria-label="离职类型">
      <option value="">全部</option>
      <c:forEach var="x" items="${types}">
        <option value="${x}"${type eq x ? ' selected' : ''}>${x.label}</option>
      </c:forEach>
    </select>
    <select class="select" name="rehire" data-autosubmit aria-label="可否回聘">
      <option value="">全部</option>
      <c:forEach var="x" items="${rehires}">
        <option value="${x}"${rehire eq x ? ' selected' : ''}>${x.label}</option>
      </c:forEach>
    </select>
  </form>
  <c:choose>
    <c:when test="${empty rows}"><t:empty kind="resigned"/></c:when>
    <c:otherwise>
    <div class="table-wrap">
      <table class="table" data-table="resigned">
        <thead>
          <tr>
            <th scope="col">证明编号</th>
            <th scope="col">工号</th>
            <th scope="col">姓名</th>
            <th scope="col">部门</th>
            <th scope="col">岗位</th>
            <th scope="col">入职日期</th>
            <th scope="col">最后工作日</th>
            <th scope="col">类型</th>
            <th scope="col">回聘</th>
            <th scope="col" class="table__num">补偿</th>
            <th scope="col">经办人</th>
            <th scope="col">办理时间</th>
            <th scope="col" class="table__actions">操作</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="row" items="${rows}">
          <tr>
            <td class="table__nowrap">${row.certNo}</td>
            <td>${row.empNo}</td>
            <td><c:out value="${row.name}"/></td>
            <td><c:out value="${row.deptName}"/></td>
            <td><c:out value="${row.position}"/></td>
            <td class="table__nowrap">${row.hireDate}</td>
            <td class="table__nowrap">${row.lastDay}</td>
            <td><c:out value="${row.type.label}"/></td>
            <td><span class="badge badge--status" data-status="${row.rehire}">${row.rehire.label}</span></td>
            <td class="table__num">${f:money(row.compensation)}</td>
            <td><c:out value="${row.handledByName}"/></td>
            <td class="table__nowrap">${f:dt(row.createdAt)}</td>
            <td class="table__actions">
              <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/resigned/view?empNo=${row.empNo}">详情</a>
              <a class="btn btn--ghost btn--sm" href="${ctx}/mgr/resigned/cert.pdf?id=${row.id}">证明</a>
            </td>
          </tr>
        </c:forEach>
        </tbody>
      </table>
    </div>
    </c:otherwise>
  </c:choose>
</t:layout>
