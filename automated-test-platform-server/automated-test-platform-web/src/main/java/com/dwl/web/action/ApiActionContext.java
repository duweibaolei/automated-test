package com.dwl.web.action;

import org.springframework.http.HttpHeaders;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import tools.jackson.databind.JsonNode;

import java.util.Map;

/**
 * 接口动作调用上下文
 *
 * @param payload   JSON 动作参数
 * @param query     URL 与表单参数
 * @param headers   请求头
 * @param multipart multipart 请求
 * @param rawBody   原始请求体，仅供签名回调等特殊动作使用
 * @Author ByDWL
 */
public record ApiActionContext(JsonNode payload, Map<String, String> query, HttpHeaders headers,
                               MultipartHttpServletRequest multipart, String rawBody) {
}
