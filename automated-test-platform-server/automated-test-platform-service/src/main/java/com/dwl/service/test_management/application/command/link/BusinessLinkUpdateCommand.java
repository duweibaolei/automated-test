package com.dwl.service.test_management.application.command.link;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 更新业务链路命令
 * <p>
 * 链路 ID 以路径参数为准，命令中不包含 linkNo 与节点列表
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        更新业务链路命令
        
        链路 ID 以路径参数为准，命令中不包含 linkNo 与节点列表
        """)
public class BusinessLinkUpdateCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路名称
     */
    @NotBlank(message = "链路名称不能为空")
    @Schema(description = "链路名称",
            example = "用户注册到首次购买全流程",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String linkName;

    /**
     * 链路描述
     */
    @Schema(description = "链路描述")
    private String description;

    /**
     * 来源：auto/manual/hybrid
     */
    @Schema(description = "来源：auto/manual/hybrid",
            example = "manual")
    private String source;

    /**
     * 状态：1-启用 0-禁用 (为空则不修改)
     */
    @Schema(description = "状态：1-启用 0-禁用 (为空则不修改)",
            example = "1")
    private Integer status;
}
