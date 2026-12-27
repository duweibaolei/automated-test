package com.dwl.service.code_analysis.application.command.scope;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单条影响范围操作命令
 * <p>
 * 用于人工删除与恢复自动，分析 ID 与范围 ID 均以接口路径为准
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        单条影响范围操作命令
        
        用于人工删除与恢复自动，分析 ID 与范围 ID 均以接口路径为准
        """)
public class ScopeSelectionTargetCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 影响范围 ID
     */
    @Schema(description = "影响范围 ID",
            example = "1")
    private Long scopeId;
}
