package com.dwl.service.code_analysis.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 引擎分析结果
 * <p>
 * 引擎端口返回的风险等级、摘要、测试建议与影响范围草稿
 * 影响范围为草稿对象，由应用层转换为领域实体
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        引擎分析结果
        
        引擎端口返回的风险等级、摘要、测试建议与影响范围草稿
        影响范围为草稿对象，由应用层转换为领域实体
        """)
public class EngineAnalysisResult implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 风险等级：high/medium/low
     */
    @Schema(description = "风险等级：high/medium/low",
            example = "low")
    private String riskLevel;

    /**
     * 变更摘要
     */
    @Schema(description = "变更摘要")
    private String summary;

    /**
     * 测试建议
     */
    @Schema(description = "测试建议")
    private String testSuggestion;

    /**
     * 影响范围草稿列表
     */
    @Schema(description = "影响范围草稿列表")
    @Builder.Default
    private List<AffectedScopeDraft> affectedScopes = new ArrayList<>();

    /**
     * 引擎返回的变更文件路径列表，用于 AI 风险评估等需要文件路径的下游， 引擎不可用时为空
     */
    @Schema(description = """
            引擎返回的变更文件路径列表，用于 AI 风险评估等需要文件路径的下游，
            引擎不可用时为空
            """)
    @Builder.Default
    private List<String> changedFilePaths = new ArrayList<>();

    /**
     * 引擎返回的补丁文本，引擎不可用或无差异时为空
     */
    @Schema(description = "引擎返回的补丁文本，引擎不可用或无差异时为空")
    private String diffPatch;

    /**
     * 变更文件数，取引擎实际 diff 统计；未取得 diff 时为空
     */
    @Schema(description = "变更文件数，取引擎实际 diff 统计；未取得 diff 时为空",
            example = "2")
    private Integer changedFiles;

    /**
     * 新增行数，取引擎实际 diff 统计；未取得 diff 时为空
     */
    @Schema(description = "新增行数，取引擎实际 diff 统计；未取得 diff 时为空",
            example = "3")
    private Integer additions;

    /**
     * 删除行数，取引擎实际 diff 统计；未取得 diff 时为空
     */
    @Schema(description = "删除行数，取引擎实际 diff 统计；未取得 diff 时为空",
            example = "1")
    private Integer deletions;

    /**
     * 补丁是否被截断
     */
    @Schema(description = "补丁是否被截断",
            example = "false")
    private boolean diffPatchTruncated;

    /**
     * 影响范围草稿
     * <p>
     * 引擎输出的影响范围描述，尚未成为领域实体
     *
     * @Author ByDWL
     */
    @Data
    @Builder
    @Schema(description = "影响范围草稿")
    public static class AffectedScopeDraft implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 范围类型
         */
        @Schema(description = "范围类型",
                example = "backend_api")
        private String scopeType;

        /**
         * 范围名称
         */
        @Schema(description = "范围名称",
                example = "后端接口变更")
        private String scopeName;

        /**
         * 范围路径/标识
         */
        @Schema(description = "范围路径/标识",
                example = "backend/api")
        private String scopePath;

        /**
         * 关联文件路径列表，引擎未返回时为空
         */
        @Schema(description = "关联文件路径列表，引擎未返回时为空")
        @Builder.Default
        private List<String> relatedFiles = new ArrayList<>();

        /**
         * 影响类型：changed_file/direct_dependent/transitive_dependent/symbol/changed_symbol/unknown
         */
        @Schema(description = "影响类型：changed_file/direct_dependent/transitive_dependent/symbol/changed_symbol/unknown",
                example = "direct_dependent")
        private String impactKind;

        /**
         * 影响依据
         */
        @Schema(description = "影响依据",
                example = "UserController.java:3 imports com.demo.service.UserService")
        private String evidence;

        /**
         * 文件变更类型：added/modified/deleted/renamed/unknown
         */
        @Schema(description = "文件变更类型：added/modified/deleted/renamed/unknown",
                example = "modified")
        private String changeType;
    }
}
