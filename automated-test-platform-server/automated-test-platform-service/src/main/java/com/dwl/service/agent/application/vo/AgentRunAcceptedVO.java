package com.dwl.service.agent.application.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * Agent 异步编排受理视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Agent 异步编排受理视图对象")
public class AgentRunAcceptedVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 编排运行 ID
     */
    @Schema(description = "编排运行 ID",
            example = "run_3f2504e04f8911d39a0c0305e82c3301")
    private String runId;

    /**
     * 当前状态
     */
    @Schema(description = "当前状态",
            example = "running")
    private String status;
}
