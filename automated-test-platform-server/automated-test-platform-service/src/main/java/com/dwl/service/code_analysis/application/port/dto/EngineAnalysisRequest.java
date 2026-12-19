package com.dwl.service.code_analysis.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 引擎分析请求
 * <p>
 * 应用层传给引擎端口的最小上下文，不包含领域实体
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        引擎分析请求
        
        应用层传给引擎端口的最小上下文，不包含领域实体
        """)
public class EngineAnalysisRequest implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID",
            example = "1")
    private Long repoId;

    /**
     * 分支名
     */
    @Schema(description = "分支名",
            example = "main")
    private String branch;

    /**
     * 起始 Commit Hash
     */
    @Schema(description = "起始 Commit Hash")
    private String startCommitHash;

    /**
     * 截止 Commit Hash
     */
    @Schema(description = "截止 Commit Hash")
    private String endCommitHash;

    /**
     * 提交信息列表
     */
    @Schema(description = "提交信息列表")
    @Builder.Default
    private List<String> commitMessages = new ArrayList<>();

    /**
     * 变更文件数
     */
    @Schema(description = "变更文件数",
            example = "5")
    private Integer changedFiles;

    /**
     * 新增行数
     */
    @Schema(description = "新增行数",
            example = "120")
    private Integer additions;

    /**
     * 删除行数
     */
    @Schema(description = "删除行数",
            example = "30")
    private Integer deletions;
}
