package com.dwl.service.execution.application.vo.node;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 执行节点概览视图对象
 * <p>
 * 汇总节点规模、运行容量、排队执行数与最小/最大实例数，并附带每节点负载
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        执行节点概览视图对象
        
        汇总节点规模、运行容量、排队执行数与最小/最大实例数，并附带每节点负载
        """)
public class ExecNodeOverviewVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点总数
     */
    @Schema(description = "节点总数",
            example = "3")
    private Integer total;

    /**
     * 健康节点数
     */
    @Schema(description = "健康节点数",
            example = "2")
    private Integer healthy;

    /**
     * 停用节点数
     */
    @Schema(description = "停用节点数",
            example = "1")
    private Integer disabled;

    /**
     * 离线节点数
     */
    @Schema(description = "离线节点数",
            example = "0")
    private Integer offline;

    /**
     * 总并发容量 (不含停用节点)
     */
    @Schema(description = "总并发容量 (不含停用节点)",
            example = "4")
    private Integer totalConcurrency;

    /**
     * 当前执行中总数 (Redis 运行态 inFlight 汇总)
     */
    @Schema(description = "当前执行中总数 (Redis 运行态 inFlight 汇总)",
            example = "1")
    private Integer runningExecutions;

    /**
     * 排队执行数 (待执行状态的执行记录)
     */
    @Schema(description = "排队执行数 (待执行状态的执行记录)",
            example = "2")
    private Long queuedExecutions;

    /**
     * 最小实例数
     */
    @Schema(description = "最小实例数",
            example = "1")
    private Integer minInstances;

    /**
     * 最大实例数
     */
    @Schema(description = "最大实例数",
            example = "5")
    private Integer maxInstances;

    /**
     * 每节点负载
     */
    @Schema(description = "每节点负载")
    private List<ExecNodeLoadVO> nodes;
}
