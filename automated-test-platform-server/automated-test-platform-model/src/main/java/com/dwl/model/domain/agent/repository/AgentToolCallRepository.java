package com.dwl.model.domain.agent.repository;

import com.dwl.model.domain.agent.entity.AgentToolCall;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Agent 工具调用记录仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；提供工具调用留痕的批量保存
 *
 * @Author ByDWL
 */
@Schema(description = """
        Agent 工具调用记录仓储接口
        
        定义在领域层，实现在基础设施层；提供工具调用留痕的批量保存
        """)
public interface AgentToolCallRepository {

    /**
     * 批量保存工具调用记录
     *
     * @param toolCalls 工具调用记录列表，空列表直接忽略
     */
    void saveAll(List<AgentToolCall> toolCalls);
}
