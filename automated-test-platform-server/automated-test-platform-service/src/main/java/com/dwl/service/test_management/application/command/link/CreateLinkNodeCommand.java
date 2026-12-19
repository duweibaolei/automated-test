package com.dwl.service.test_management.application.command.link;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 创建链路节点命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "创建链路节点命令")
public class CreateLinkNodeCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点顺序
     */
    @NotNull(message = "节点顺序不能为空")
    @Schema(description = "节点顺序",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer nodeOrder;

    /**
     * 节点类型：frontend_page/backend_api/backend_service/database_table
     */
    @NotBlank(message = "节点类型不能为空")
    @Schema(description = "节点类型：frontend_page/backend_api/backend_service/database_table",
            example = "frontend_page",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String nodeType;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    @Schema(description = "节点名称",
            example = "登录页面",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String nodeName;

    /**
     * 节点标识 (如接口路径、表名)
     */
    @Schema(description = "节点标识 (如接口路径、表名)",
            example = "/api/auth/login")
    private String nodeIdentifier;

    /**
     * 断言规则
     */
    @Schema(description = "断言规则")
    private String assertRule;
}
