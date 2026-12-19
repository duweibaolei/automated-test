package com.dwl.model.domain.quality.port;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 质量日统计快照
 * <p>
 * 按任务结束时间归日聚合的原始计数，按「环境 + 浏览器」维度拆分；通过率由调用方按统一口径计算
 *
 * @param statDate        统计日期
 * @param envId           执行环境 ID，0 表示未指定
 * @param envName         执行环境名称，未指定时为 null
 * @param browserType     浏览器类型
 * @param totalCases      总用例数（去重用例）
 * @param totalExecuted   执行记录数
 * @param totalPassed     通过数
 * @param totalFailed     失败数（含 error）
 * @param autoCases       自动来源用例数
 * @param manualCases     手动来源用例数
 * @param hybridCases     混合来源用例数
 * @param newDefects      新增缺陷数
 * @param resolvedDefects 解决缺陷数
 * @Author ByDWL
 */
@Schema(description = """
        质量日统计快照
        
        按任务结束时间归日聚合的原始计数，按「环境 + 浏览器」维度拆分；通过率由调用方按统一口径计算
        """)
public record DailyQualitySnapshot(
        @Schema(description = "统计日期") LocalDate statDate,
        @Schema(description = "执行环境ID，0-未指定") Long envId,
        @Schema(description = "执行环境名称") String envName,
        @Schema(description = "浏览器类型") String browserType,
        @Schema(description = "总用例数") Integer totalCases,
        @Schema(description = "执行记录数") Integer totalExecuted,
        @Schema(description = "通过数") Integer totalPassed,
        @Schema(description = "失败数") Integer totalFailed,
        @Schema(description = "自动来源用例数") Integer autoCases,
        @Schema(description = "手动来源用例数") Integer manualCases,
        @Schema(description = "混合来源用例数") Integer hybridCases,
        @Schema(description = "新增缺陷数") Integer newDefects,
        @Schema(description = "解决缺陷数") Integer resolvedDefects
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
