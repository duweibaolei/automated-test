package com.dwl.service.execution.application.vo.node;

import com.dwl.common.enums.execution.ExecNodeStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行节点运行负载视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "执行节点运行负载视图对象")
public class ExecNodeLoadVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID
     */
    @Schema(description = "节点 ID")
    private Long id;

    /**
     * 节点名称
     */
    @Schema(description = "节点名称",
            example = "node-01")
    private String nodeName;

    /**
     * 节点状态
     */
    @Schema(description = "节点状态",
            example = "healthy",
            implementation = ExecNodeStatus.class)
    private String status;

    /**
     * 在飞任务数
     */
    @Schema(description = "在飞任务数",
            example = "1")
    private Integer inFlight;

    /**
     * 最大并发
     */
    @Schema(description = "最大并发",
            example = "2")
    private Integer maxConcurrent;

    /**
     * 负载百分比 (0-100)
     */
    @Schema(description = "负载百分比 (0-100)",
            example = "50")
    private Integer loadPercent;
}
