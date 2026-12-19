package com.dwl.web.action;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import tools.jackson.databind.JsonNode;

/**
 * 统一接口动作请求
 * <p>
 * action 指定业务动作，payload 按该动作的方法参数定义绑定；无参动作可以不传 payload。
 *
 * @Author ByDWL
 */
@Schema(description = "统一接口动作请求")
public record ApiActionRequest(
        @NotBlank(message = "接口动作不能为空")
        @Schema(description = "业务动作编码", requiredMode = Schema.RequiredMode.REQUIRED)
        String action,
        @Schema(description = "动作参数对象")
        JsonNode payload) {
}
