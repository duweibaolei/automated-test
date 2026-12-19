package com.dwl.service.execution.application.command.node.runtime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行节点心跳命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "执行节点心跳命令")
public class ExecNodeHeartbeatCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID
     */
    @Schema(description = "节点 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;
}
