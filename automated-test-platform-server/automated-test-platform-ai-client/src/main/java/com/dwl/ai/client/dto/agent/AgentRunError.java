package com.dwl.ai.client.dto.agent;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Agent 子任务错误
 * <p>
 * 对齐 AI 服务 app/agents/contracts/outcome.py 的 SubTaskError。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        Agent 子任务错误
        
        对齐 AI 服务 app/agents/contracts/outcome.py 的 SubTaskError。
        """)
public class AgentRunError {

    /**
     * 错误码 (本轮为字符串码，数字段位待定)
     */
    @Schema(description = "错误码")
    private String code;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String message;

    /**
     * 是否可重试
     */
    @Schema(description = "是否可重试")
    private Boolean retryable;
}
