package com.dwl.service.code_analysis.application.command.scope;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 批量调整圈选结果命令
 * <p>
 * 人工覆盖影响范围的入选状态，分析 ID 以接口路径为准
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        批量调整圈选结果命令
        
        人工覆盖影响范围的入选状态，分析 ID 以接口路径为准
        """)
public class UpdateScopeSelectionCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 调整项列表
     */
    @NotEmpty(message = "调整项不能为空")
    @Valid
    @Schema(description = "调整项列表",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Item> items;

    /**
     * 调整原因
     */
    @Size(max = 500, message = "调整原因不能超过 500 字符")
    @Schema(description = "调整原因",
            example = "回归范围需补充核心登录链路")
    private String reason;

    /**
     * 单条调整项
     */
    @Data
    @Builder
    @Schema(description = "单条调整项")
    public static class Item implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 影响范围 ID
         */
        @NotNull(message = "影响范围 ID 不能为空")
        @Schema(description = "影响范围 ID",
                example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED)
        private Long scopeId;

        /**
         * 是否选入回归范围
         */
        @NotNull(message = "入选状态不能为空")
        @Schema(description = "是否选入回归范围",
                example = "true",
                requiredMode = Schema.RequiredMode.REQUIRED)
        private Boolean selected;
    }
}
