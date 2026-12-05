<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- 请求属性：view（ProfileView）。只读档案，不含任何薪资字段 --%>
<t:layout title="用户档案" nav="hr-users" pageId="user-view">
  <%@ include file="/WEB-INF/jsp/shared/profile-readonly.jspf" %>
</t:layout>
