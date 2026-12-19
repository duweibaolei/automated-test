package com.dwl.model.domain.execution.port.context;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 执行环境上下文读模型
 * <p>
 * 执行域派发任务前获得的环境快照，含基础 URL、合并后的变量与敏感键；
 * 变量按「全局 → 环境级」覆盖，baseUrl 作为内置变量注入
 *
 * @param envId      环境 ID
 * @param envCode    环境编码
 * @param envName    环境名称
 * @param baseUrl    基础 URL
 * @param status     环境状态：1-启用 0-禁用
 * @param variables  合并后的变量
 * @param secretKeys 敏感变量键
 * @Author ByDWL
 */
@Schema(description = """
        执行环境上下文读模型
        
        执行域派发任务前获得的环境快照，含基础 URL、合并后的变量与敏感键；
        变量按「全局 → 环境级」覆盖，baseUrl 作为内置变量注入
        """)
public record EnvironmentContext(
        @Schema(description = "环境 ID") Long envId,
        @Schema(description = "环境编码") String envCode,
        @Schema(description = "环境名称") String envName,
        @Schema(description = "基础 URL") String baseUrl,
        @Schema(description = "环境状态") Integer status,
        @Schema(description = "合并后的变量") Map<String, String> variables,
        @Schema(description = "敏感变量键") List<String> secretKeys
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
