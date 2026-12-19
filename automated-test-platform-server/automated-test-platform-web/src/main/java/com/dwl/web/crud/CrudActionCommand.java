package com.dwl.web.crud;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import tools.jackson.databind.JsonNode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 通用增删改查动作命令
 *
 * @param resource  资源名称
 * @param operation 操作类型：list、create、update、delete
 * @param id        更新或删除的资源 ID
 * @param data      查询条件或创建、更新命令数据
 * @Author ByDWL
 */
@Schema(description = "通用增删改查动作命令")
public record CrudActionCommand(
        @NotBlank(message = "资源名称不能为空") String resource,
        @NotBlank(message = "操作类型不能为空") String operation,
        Long id,
        JsonNode data) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
