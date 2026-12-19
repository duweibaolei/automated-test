package com.dwl.service.execution.application.command.node;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 停用执行节点命令
 * <p>
 * 人工停用节点后节点不参与任务派发，心跳只刷新时间而不会恢复状态
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        停用执行节点命令
        
        人工停用节点后节点不参与任务派发，心跳只刷新时间而不会恢复状态
        """)
public class DisableExecNodeCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID
     */
    @Schema(description = "节点 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;
}
