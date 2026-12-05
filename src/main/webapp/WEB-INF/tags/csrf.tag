<%@ tag pageEncoding="UTF-8" body-content="empty" description="表单隐藏字段 _csrf" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<input type="hidden" name="_csrf" value="${fn:escapeXml(sessionScope.csrfToken)}">
