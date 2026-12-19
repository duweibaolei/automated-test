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
 * 链路节点质量统计实体
 * <p>
 * 质量报表域内按报告落库的节点级指标，节点通过率由本模型独立承载
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("link_node_quality_stat")
@Schema(description = """
        链路节点质量统计实体
        
        质量报表域内按报告落库的节点级指标，节点通过率由本模型独立承载
        """)
public class LinkNodeQualityStat extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路 ID
     */
    @Schema(description = "链路 ID")
    private Long linkId;

    /**
     * 链路节点 ID
     */
    @Schema(description = "链路节点 ID")
    private Long linkNodeId;

    /**
     * 节点顺序
     */
    @Schema(description = "节点顺序")
    private Integer nodeOrder;

    /**
     * 节点类型
     */
    @Schema(description = "节点类型")
    private String nodeType;

    /**
     * 节点名称快照
     */
    @Schema(description = "节点名称快照")
    private String nodeName;

    /**
     * 报告 ID
     */
    @Schema(description = "报告 ID")
    private Long reportId;

    /**
     * 执行用例数
     */
    @Schema(description = "执行用例数")
    private Integer executedCases;

    /**
     * 通过用例数
     */
    @Schema(description = "通过用例数")
    private Integer passedCases;

    /**
     * 失败用例数
     */
    @Schema(description = "失败用例数")
    private Integer failedCases;

    /**
     * 节点通过率（%）
     */
    @Schema(description = "节点通过率（%）")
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
