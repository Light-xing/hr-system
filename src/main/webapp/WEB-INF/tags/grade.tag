<%@ tag pageEncoding="UTF-8" body-content="empty" description="绩效档徽章：<t:grade value='E+' label='超出预期+'/>" %>
<%@ attribute name="value" required="true" %>
<%@ attribute name="label" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:if test="${not empty value}"><span class="badge badge--grade" data-grade="${fn:escapeXml(value)}"<c:if test="${not empty label}"> title="${fn:escapeXml(label)}"</c:if>>${fn:escapeXml(value)}</span></c:if>
