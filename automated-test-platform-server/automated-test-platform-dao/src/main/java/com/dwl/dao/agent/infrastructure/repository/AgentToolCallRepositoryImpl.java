package com.dwl.dao.agent.infrastructure.repository;

import com.dwl.dao.agent.mapper.AgentToolCallMapper;
import com.dwl.model.domain.agent.entity.AgentToolCall;
import com.dwl.model.domain.agent.repository.AgentToolCallRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * Agent 工具调用记录仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 AgentToolCallRepository 接口。逐条写入工具调用留痕。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@Schema(description = """
        Agent 工具调用记录仓储实现
        
        基础设施层，实现领域层定义的 AgentToolCallRepository 接口。
        逐条写入工具调用留痕。
        """)
public class AgentToolCallRepositoryImpl implements AgentToolCallRepository {

    private final AgentToolCallMapper agentToolCallMapper;

    /**
     * 批量保存工具调用记录
     *
     * @param toolCalls 工具调用记录列表，空列表直接忽略
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAll(List<AgentToolCall> toolCalls) {
        if (Objects.isNull(toolCalls) || toolCalls.isEmpty()) {
            return;
        }
        toolCalls.forEach(agentToolCallMapper::insert);
        log.info("Agent 批量保存：count={}", toolCalls.size());
    }
}
