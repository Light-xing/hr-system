<%@ tag pageEncoding="UTF-8" body-content="empty" description="空状态占位：不输出可见文字，由样式表现（GUI 约束：不为空白区域加说明文字）" %>
<%@ attribute name="label" required="false" description="读屏用的说明，默认“暂无数据”" %>
<%@ attribute name="kind" required="false" description="空状态类型，输出到 data-kind，供样式选择插图" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<div class="empty" role="status" data-kind="${fn:escapeXml(kind)}" aria-label="${empty label ? '暂无数据' : fn:escapeXml(label)}"></div>
