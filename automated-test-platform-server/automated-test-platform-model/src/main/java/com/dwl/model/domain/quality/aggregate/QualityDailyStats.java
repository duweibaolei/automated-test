package com.dwl.model.domain.quality.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 质量趋势日统计聚合根
 * <p>
 * 质量报表域的聚合根，按日聚合的质量度量统计数据
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("quality_daily_stats")
@Schema(description = """
        质量趋势日统计聚合根
        
        质量报表域的聚合根，按日聚合的质量度量统计数据
        """)
public class QualityDailyStats extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 统计日期
     */
    @Schema(description = "统计日期",
            example = "2026-01-01")
    private LocalDate statDate;

    /**
     * 执行环境 ID，0 表示未指定
     */
    @Schema(description = "执行环境 ID，0 表示未指定",
            example = "1")
    private Long envId;

    /**
     * 执行环境名称快照
     */
    @Schema(description = "执行环境名称快照",
            example = "预发布环境")
    private String envName;

    /**
     * 浏览器类型
     */
    @Schema(description = "浏览器类型",
            example = "chromium")
    private String browserType;

    /**
     * 总用例数
     */
    @Schema(description = "总用例数",
            example = "100")
    private Integer totalCases;

    /**
     * 执行用例数
     */
    @Schema(description = "执行用例数",
            example = "80")
    private Integer totalExecuted;

    /**
     * 通过数
     */
    @Schema(description = "通过数",
            example = "72")
    private Integer totalPassed;

    /**
     * 失败数
     */
    @Schema(description = "失败数",
            example = "8")
    private Integer totalFailed;

    /**
     * 通过率（%）
     */
    @Schema(description = "通过率（%）",
            example = "90.00")
    private BigDecimal passRate;

    /**
     * 新增缺陷数
     */
    @Schema(description = "新增缺陷数",
            example = "3")
    private Integer newDefects;

    /**
     * 解决缺陷数
     */
    @Schema(description = "解决缺陷数",
            example = "2")
    private Integer resolvedDefects;

    /**
     * 自动来源用例数
     */
    @Schema(description = "自动来源用例数",
            example = "40")
    private Integer autoCases;

    /**
     * 手动来源用例数
     */
    @Schema(description = "手动来源用例数",
            example = "50")
    private Integer manualCases;

    /**
     * 混合来源用例数
     */
    @Schema(description = "混合来源用例数",
            example = "10")
    private Integer hybridCases;

    /**
     * 更新时间
     */

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建质量日统计
     *
     * @param statDate    统计日期
     * @param envId       执行环境 ID
     * @param browserType 浏览器类型
     * @param metrics     统计指标参数
     * @return 新质量日统计
     */
    public static QualityDailyStats create(LocalDate statDate, Long envId, String browserType,
                                           Metrics metrics) {
        return QualityDailyStats.builder()
                .statDate(statDate).envId(envId).browserType(browserType)
                .envName(metrics.envName()).totalCases(metrics.totalCases())
                .totalExecuted(metrics.totalExecuted()).totalPassed(metrics.totalPassed())
                .totalFailed(metrics.totalFailed()).passRate(metrics.passRate())
                .newDefects(metrics.newDefects()).resolvedDefects(metrics.resolvedDefects())
                .autoCases(metrics.autoCases()).manualCases(metrics.manualCases())
                .hybridCases(metrics.hybridCases()).build();
    }

    /**
     * 覆盖刷新日统计
     * <p>
     * 同一日期重复统计时整体覆盖，保证快照幂等
     *
     * @param metrics 统计指标参数
     */
    public void refresh(Metrics metrics) {
        this.envName = metrics.envName();
        this.totalCases = metrics.totalCases();
        this.totalExecuted = metrics.totalExecuted();
        this.totalPassed = metrics.totalPassed();
        this.totalFailed = metrics.totalFailed();
        this.passRate = metrics.passRate();
        this.newDefects = metrics.newDefects();
        this.resolvedDefects = metrics.resolvedDefects();
        this.autoCases = metrics.autoCases();
        this.manualCases = metrics.manualCases();
        this.hybridCases = metrics.hybridCases();
    }

    /**
     * 质量日统计指标参数
     * <p>
     * 打包同一「环境 + 浏览器」维度的统计计数与通过率，避免长位置参数顺序写反
     *
     * @param envName         执行环境名称
     * @param totalCases      总用例数
     * @param totalExecuted   执行记录数
     * @param totalPassed     通过数
     * @param totalFailed     失败数
     * @param passRate        通过率
     * @param newDefects      新增缺陷数
     * @param resolvedDefects 解决缺陷数
     * @param autoCases       自动来源用例数
     * @param manualCases     手动来源用例数
     * @param hybridCases     混合来源用例数
     * @Author ByDWL
     */
    @Builder
    @Schema(description = """
            质量日统计指标参数
            
            打包同一「环境 + 浏览器」维度的统计计数与通过率，避免长位置参数顺序写反
            """)
    public record Metrics(
            @Schema(description = "执行环境名称") String envName,
            @Schema(description = "总用例数") Integer totalCases,
            @Schema(description = "执行记录数") Integer totalExecuted,
            @Schema(description = "通过数") Integer totalPassed,
            @Schema(description = "失败数") Integer totalFailed,
            @Schema(description = "通过率（%）") BigDecimal passRate,
            @Schema(description = "新增缺陷数") Integer newDefects,
            @Schema(description = "解决缺陷数") Integer resolvedDefects,
            @Schema(description = "自动来源用例数") Integer autoCases,
            @Schema(description = "手动来源用例数") Integer manualCases,
            @Schema(description = "混合来源用例数") Integer hybridCases
    ) implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
    }

}
