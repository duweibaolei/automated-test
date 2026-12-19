package com.dwl.ai.client.dto.agent;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 异步编排受理结果
 * <p>
 * 对齐 AI 服务 app/agents/contracts/result.py 的 AgentRunAccepted。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        异步编排受理结果
        
        对齐 AI 服务 app/agents/contracts/result.py 的 AgentRunAccepted。
        """)
public class AgentRunAccepted {

    /**
     * 编排运行 ID
     */
    @Schema(description = "编排运行 ID")
    private String runId;

    /**
     * 当前状态
     */
    @Schema(description = "当前状态")
    private String status;
}
