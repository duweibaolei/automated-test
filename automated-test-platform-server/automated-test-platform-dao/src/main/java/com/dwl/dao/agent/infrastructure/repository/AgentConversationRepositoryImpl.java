package com.dwl.dao.agent.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.agent.ConversationRole;
import com.dwl.dao.agent.mapper.AgentConversationMapper;
import com.dwl.model.domain.agent.aggregate.AgentConversation;
import com.dwl.model.domain.agent.repository.AgentConversationRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Agent 对话记录仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 AgentConversationRepository 接口。
 * 负责对话聚合根的读写与编排回写判定。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@Schema(description = """
        Agent 对话记录仓储实现
        
        基础设施层，实现领域层定义的 AgentConversationRepository 接口。
        负责对话聚合根的读写与编排回写判定。
        """)
public class AgentConversationRepositoryImpl implements AgentConversationRepository {

    private final AgentConversationMapper agentConversationMapper;

    /**
     * 保存对话记录（新增或更新）
     *
     * @param conversation 对话记录
     * @return 保存后的对话记录
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentConversation save(AgentConversation conversation) {
        agentConversationMapper.insertOrUpdate(conversation);
        return conversation;
    }

    /**
     * 判断该编排运行是否已回写汇总消息
     *
     * @param runId 编排运行 ID
     * @return 已回写返回 true
     */
    @Override
    public boolean existsByRunId(String runId) {
        return agentConversationMapper.exists(new LambdaQueryWrapper<AgentConversation>()
                .eq(AgentConversation::getRunId, runId)
                .eq(AgentConversation::getRole, ConversationRole.MASTER.getCode()));
    }
}
