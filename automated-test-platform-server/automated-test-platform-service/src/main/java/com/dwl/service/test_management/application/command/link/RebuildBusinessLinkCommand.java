package com.dwl.service.test_management.application.command.link;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 重建业务链路命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "重建业务链路命令")
public class RebuildBusinessLinkCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路 ID，由路径参数回填
     */
    @Schema(description = "链路 ID，由路径参数回填",
            example = "1")
    private Long linkId;

    /**
     * 变更分析 ID
     */
    @NotNull(message = "变更分析 ID 不能为空")
    @Schema(description = "变更分析 ID，依赖图按其影响范围重建",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long analysisId;
}
