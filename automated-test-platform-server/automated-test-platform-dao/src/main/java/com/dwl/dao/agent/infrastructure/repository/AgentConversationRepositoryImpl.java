package com.dwl.dao.agent.infrastructure.repository;

import com.dwl.dao.common.repository.MyBatisAggregateRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.agent.ConversationRole;
import com.dwl.dao.agent.mapper.AgentConversationMapper;
import com.dwl.model.domain.agent.aggregate.AgentConversation;
import com.dwl.model.domain.agent.repository.AgentConversationRepository;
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
public class AgentConversationRepositoryImpl extends MyBatisAggregateRepository<AgentConversation, Long, AgentConversationMapper> implements AgentConversationRepository {

    /** 协作依赖：{@link AgentConversationMapper} */
    private final AgentConversationMapper agentConversationMapper;

    /**
     * 保存对话记录（新增或更新）
     *
     * @param conversation 对话记录
     * @return 保存后的对话记录
     */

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

    /**
     * 获取 MyBatis-Plus 映射器
     *
     * @return AgentConversationMapper 映射器
     */
    @Override
    protected AgentConversationMapper mapper() {
        return agentConversationMapper;
    }
}
