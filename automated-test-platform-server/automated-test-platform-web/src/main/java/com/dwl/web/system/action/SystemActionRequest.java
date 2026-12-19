package com.dwl.web.system.action;

import com.dwl.common.audit.AuditActionAware;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import tools.jackson.databind.JsonNode;

import java.util.Objects;

/**
 * 系统管理动作请求
 * <p>
 * resource 标识系统资源，operation 标识查询目标或写操作类型，
 * id 为主资源 ID，dataId 为子资源 ID，data 保存强类型 Query 或 Command 的业务字段。
 *
 * @param resource  资源名称
 * @param operation 查询目标或写操作类型
 * @param id        主资源 ID
 * @param dataId    子资源 ID
 * @param data      查询条件或写入命令数据
 * @Author ByDWL
 */
@Schema(description = "系统管理动作请求")
public record SystemActionRequest(
        @NotBlank(message = "资源名称不能为空")
        @Schema(description = "资源名称", requiredMode = Schema.RequiredMode.REQUIRED)
        String resource,
        @NotBlank(message = "操作类型不能为空")
        @Schema(description = "查询目标或写操作类型", requiredMode = Schema.RequiredMode.REQUIRED)
        String operation,
        @Schema(description = "主资源 ID") Long id,
        @Schema(description = "子资源 ID") Long dataId,
        @Schema(description = "查询条件或写入命令数据") JsonNode data) implements AuditActionAware {
    /**
     * 生成审计动作标识
     *
     * @return 资源名称与操作类型拼接的动作标识
     */
    @Override
    public String auditAction() {
        return resource + "_" + operation;
    }

    /**
     * 解析审计目标 ID
     * <p>
     * 用户类操作优先取请求体中的 username，其余场景取主资源 ID
     *
     * @return 审计目标 ID，无法解析时返回 null
     */
    @Override
    public String auditTargetId() {
        if (Objects.nonNull(data) && data.isObject()) {
            JsonNode username = data.get("username");
            if (Objects.nonNull(username) && !username.isNull()) {
                return username.asString();
            }
        }
        return Objects.isNull(id) ? null : String.valueOf(id);
    }

    /**
     * 获取审计目标类型
     *
     * @return 资源名称
     */
    @Override
    public String auditTargetType() {
        return resource;
    }
}
