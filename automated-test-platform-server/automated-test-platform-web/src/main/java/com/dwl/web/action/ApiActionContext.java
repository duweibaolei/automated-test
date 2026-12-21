package com.dwl.web.action;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = """
        接口动作调用上下文
        
        统一入口分发动作时携带的请求上下文，包含 JSON 载荷、查询参数、请求头与 multipart 等原始信息
        """)
public record ApiActionContext(
        @Schema(description = "JSON 动作参数")
        JsonNode payload,
        @Schema(description = "URL 与表单参数")
        Map<String, String> query,
        @Schema(description = "请求头")
        HttpHeaders headers,
        @Schema(description = "multipart 请求")
        MultipartHttpServletRequest multipart,
        @Schema(description = "原始请求体，仅供签名回调等特殊动作使用")
        String rawBody) {
}
