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
 * 链路分析结果视图对象
 * <p>
 * 链路级与节点级指标均来自质量域的持久化统计表，不在查询时从执行结果临时计算
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        链路分析结果视图对象
        
        链路级与节点级指标均来自质量域的持久化统计表，不在查询时从执行结果临时计算
        """)
public class LinkAnalysisResultVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路列表
     */
    @Schema(description = "链路列表")
    private List<LinkItem> items;

    /**
     * 概览统计
     */
    @Schema(description = "概览统计")
    private LinkOverview overview;

    /**
     * 链路项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "链路项")
    public static class LinkItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 链路 ID
         */
        @Schema(description = "链路 ID")
        private Long id;

        /**
         * 链路编号
         */
        @Schema(description = "链路编号")
        private String linkNo;

        /**
         * 链路名称
         */
        @Schema(description = "链路名称")
        private String linkName;

        /**
         * 通过率（%）
         */
        @Schema(description = "通过率（%）")
        private BigDecimal passRate;

        /**
         * 执行用例数
         */
        @Schema(description = "执行用例数")
        private Integer executedCases;

        /**
         * 失败用例数
         */
        @Schema(description = "失败用例数")
        private Integer failedCases;

        /**
         * 平均耗时（毫秒）
         */
        @Schema(description = "平均耗时（毫秒）")
        private Long avgDurationMs;

        /**
         * 节点列表
         */
        @Schema(description = "节点列表")
        private List<LinkNodeItem> nodes;
    }

    /**
     * 链路节点项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "链路节点项")
    public static class LinkNodeItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 节点名称
         */
        @Schema(description = "节点名称")
        private String name;

        /**
         * 节点类型
         */
        @Schema(description = "节点类型")
        private String type;

        /**
         * 通过率（%）
         */
        @Schema(description = "通过率（%）")
        private BigDecimal passRate;

        /**
         * 状态：passed/warning/failed
         */
        @Schema(description = "状态：passed/warning/failed")
        private String status;

        /**
         * 用例数
         */
        @Schema(description = "用例数")
        private Integer caseCount;
    }

    /**
     * 链路概览
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "链路概览")
    public static class LinkOverview implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 链路总数
         */
        @Schema(description = "链路总数")
        private Integer total;

        /**
         * 健康链路数
         */
        @Schema(description = "健康链路数")
        private Integer healthy;

        /**
         * 风险链路数
         */
        @Schema(description = "风险链路数")
        private Integer risk;

        /**
         * 异常链路数
         */
        @Schema(description = "异常链路数")
        private Integer abnormal;
    }
}
