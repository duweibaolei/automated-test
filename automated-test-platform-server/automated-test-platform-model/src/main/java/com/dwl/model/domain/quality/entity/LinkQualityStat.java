package com.dwl.model.domain.quality.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 链路质量统计实体
 * <p>
 * 质量报表域内按报告落库的链路级指标，查询时直接读取，不从执行结果临时计算
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("link_quality_stat")
@Schema(description = """
        链路质量统计实体
        
        质量报表域内按报告落库的链路级指标，查询时直接读取，不从执行结果临时计算
        """)
public class LinkQualityStat extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路 ID
     */
    @Schema(description = "链路 ID")
    private Long linkId;

    /**
     * 链路编号快照
     */
    @Schema(description = "链路编号快照")
    private String linkNo;

    /**
     * 链路名称快照
     */
    @Schema(description = "链路名称快照")
    private String linkName;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long reportId;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID")
    private Long taskId;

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
     * 链路通过率（%）
     */
    @Schema(description = "链路通过率（%）")
    private BigDecimal passRate;

    /**
     * 平均执行耗时（毫秒）
     */
    @Schema(description = "平均执行耗时（毫秒）")
    private Long avgDurationMs;

    /**
     * 统计日期
     */
    @Schema(description = "统计日期")
    private LocalDate statDate;

}
