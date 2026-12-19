package com.dwl.model.domain.agent.repository;

import com.dwl.model.domain.agent.aggregate.AgentConversation;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Agent 对话记录仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；提供对话聚合根的保存与编排运行回写判定
 *
 * @Author ByDWL
 */
@Schema(description = """
        Agent 对话记录仓储接口
        
        定义在领域层，实现在基础设施层；提供对话聚合根的保存与编排运行回写判定
        """)
public interface AgentConversationRepository {

    /**
     * 保存对话记录 (新增或更新)
     *
     * @param conversation 对话记录
     * @return 保存后的对话记录
     */
    AgentConversation save(AgentConversation conversation);

    /**
     * 判断该编排运行是否已回写汇总消息
     * <p>
     * 以 master 角色的汇总行为幂等键，用户原始消息在受理时单独落库，不参与该判定
     *
     * @param runId 编排运行 ID
     * @return 已回写返回 true
     */
    boolean existsByRunId(String runId);
}
