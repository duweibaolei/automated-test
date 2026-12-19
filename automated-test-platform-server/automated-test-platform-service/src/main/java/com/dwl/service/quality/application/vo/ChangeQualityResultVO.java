package com.dwl.service.quality.application.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 变更质量结果视图对象
 * <p>
 * 变更质量按用例粒度返回，每个分析下挂载具体用例的通过率与缺陷数
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        变更质量结果视图对象
        
        变更质量按用例粒度返回，每个分析下挂载具体用例的通过率与缺陷数
        """)
public class ChangeQualityResultVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更质量明细
     */
    @Schema(description = "变更质量明细")
    private List<ChangeItem> items;

    /**
     * 概览统计
     */
    @Schema(description = "概览统计")
    private ChangeOverview overview;

    /**
     * 变更质量项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "变更质量项")
    public static class ChangeItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 分析 ID
         */
        @Schema(description = "分析 ID")
        private Long id;

        /**
         * 分析编号
         */
        @Schema(description = "分析编号")
        private String analysisNo;

        /**
         * 分析名称
         */
        @Schema(description = "分析名称")
        private String analysisName;

        /**
         * 分支名
         */
        @Schema(description = "分支名")
        private String branchName;

        /**
         * 版本
         */
        @Schema(description = "版本")
        private String version;

        /**
         * 新增行数
         */
        @Schema(description = "新增行数")
        private Integer addedLines;

        /**
         * 删除行数
         */
        @Schema(description = "删除行数")
        private Integer deletedLines;

        /**
         * 代码量占比（%）
         */
        @Schema(description = "代码量占比（%）")
        private BigDecimal codeVolumePercent;

        /**
         * 新增缺陷数
         */
        @Schema(description = "新增缺陷数")
        private Integer newDefects;

        /**
         * 缺陷摘要
         */
        @Schema(description = "缺陷摘要")
        private String defectSummary;

        /**
         * 通过率（%）
         */
        @Schema(description = "通过率（%）")
        private BigDecimal passRate;

        /**
         * 用例明细
         */
        @Schema(description = "用例明细")
        private List<ChangeCaseItem> cases;
    }

    /**
     * 变更用例质量项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "变更用例质量项")
    public static class ChangeCaseItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 用例 ID
         */
        @Schema(description = "用例 ID")
        private Long caseId;

        /**
         * 用例编号
         */
        @Schema(description = "用例编号")
        private String caseNo;

        /**
         * 用例名称
         */
        @Schema(description = "用例名称")
        private String caseName;

        /**
         * 执行次数
         */
        @Schema(description = "执行次数")
        private Integer executionCount;

        /**
         * 通过次数
         */
        @Schema(description = "通过次数")
        private Integer passedCount;

        /**
         * 失败次数
         */
        @Schema(description = "失败次数")
        private Integer failedCount;

        /**
         * 通过率（%）
         */
        @Schema(description = "通过率（%）")
        private BigDecimal passRate;

        /**
         * 缺陷数
         */
        @Schema(description = "缺陷数")
        private Integer defectCount;
    }

    /**
     * 变更质量概览
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "变更质量概览")
    public static class ChangeOverview implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 分析总数
         */
        @Schema(description = "分析总数")
        private Integer analysisTotal;

        /**
         * 变更行数
         */
        @Schema(description = "变更行数")
        private Integer changedLines;

        /**
         * 平均通过率（%）
         */
        @Schema(description = "平均通过率（%）")
        private BigDecimal avgPassRate;

        /**
         * 新增缺陷数
         */
        @Schema(description = "新增缺陷数")
        private Integer newDefects;
    }
}
