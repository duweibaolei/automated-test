package com.dwl.service.code_analysis.application.vo.analysis;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 变更分析统计概览视图对象
 * <p>
 * 风险等级按生效等级统计：有人工调整时取人工值，否则取 AI 风险等级
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        变更分析统计概览视图对象
        
        风险等级按生效等级统计：有人工调整时取人工值，否则取 AI 风险等级
        """)
public class ChangeAnalysisStatisticsVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析总数
     */
    @Schema(description = "分析总数",
            example = "42")
    private Long total;

    /**
     * 已完成数量
     */
    @Schema(description = "已完成数量",
            example = "36")
    private Long completed;

    /**
     * 执行中数量
     */
    @Schema(description = "执行中数量",
            example = "2")
    private Long running;

    /**
     * 失败数量
     */
    @Schema(description = "失败数量",
            example = "4")
    private Long failed;

    /**
     * 高风险数量 (生效等级)
     */
    @Schema(description = "高风险数量 (生效等级)",
            example = "8")
    private Long highRisk;

    /**
     * 中风险数量 (生效等级)
     */
    @Schema(description = "中风险数量 (生效等级)",
            example = "20")
    private Long mediumRisk;

    /**
     * 低风险数量 (生效等级)
     */
    @Schema(description = "低风险数量 (生效等级)",
            example = "14")
    private Long lowRisk;

    /**
     * Webhook 自动触发数量
     */
    @Schema(description = "Webhook 自动触发数量",
            example = "30")
    private Long autoTriggered;

    /**
     * 手动触发数量
     */
    @Schema(description = "手动触发数量",
            example = "12")
    private Long manualTriggered;
}
