package com.dwl.dao.agent.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.agent.mapper.AgentMemoryMapper;
import com.dwl.model.domain.agent.aggregate.AgentMemory;
import com.dwl.model.domain.agent.repository.AgentMemoryRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.common.DaoConstant.LIMIT_ONE;

/**
 * Agent 长期记忆仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 AgentMemoryRepository 接口。支持逐条写入、批量写入与按去重键查询。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@Schema(description = """
        Agent 长期记忆仓储实现
        
        基础设施层，实现领域层定义的 AgentMemoryRepository 接口。
        支持逐条写入、批量写入与按去重键查询。
        """)
public class AgentMemoryRepositoryImpl implements AgentMemoryRepository {

    private final AgentMemoryMapper agentMemoryMapper;

    /**
     * 批量保存记忆
     *
     * @param memories 记忆列表，空列表直接忽略
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAll(List<AgentMemory> memories) {
        if (Objects.isNull(memories) || memories.isEmpty()) {
            return;
        }
        agentMemoryMapper.insertOrUpdate(memories);
        log.info("Agent 批量保存记忆：count={}", memories.size());
    }

    /**
     * 按去重键查询记忆
     *
     * @param sourceType 来源类型
     * @param patternKey 模式键
     * @return 命中的记忆
     */
    @Override
    public Optional<AgentMemory> findOne(String sourceType, String patternKey) {
        List<AgentMemory> memories = agentMemoryMapper.selectList(new LambdaQueryWrapper<AgentMemory>()
                .eq(AgentMemory::getSourceType, sourceType)
                .eq(AgentMemory::getPatternKey, patternKey)
                .orderByDesc(AgentMemory::getUpdatedAt)
                .orderByDesc(AgentMemory::getId)
                .last(LIMIT_ONE));
        return memories.stream().findFirst();
    }

    /**
     * 保存单条记忆（新增或更新）
     *
     * @param memory 记忆聚合根
     * @return 保存后的记忆
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentMemory save(AgentMemory memory) {
        agentMemoryMapper.insertOrUpdate(memory);
        return memory;
    }

    /**
     * 更新记忆向量字段
     *
     * @param memory 已含向量的记忆
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateEmbedding(AgentMemory memory) {
        if (Objects.isNull(memory) || Objects.isNull(memory.getId())) {
            return;
        }
        agentMemoryMapper.updateById(memory);
    }

    /**
     * 查询语义召回候选
     *
     * @param embeddingModel 向量模型，为空表示不限模型
     * @param limit          候选数量上限
     * @return 已向量化的记忆
     */
    @Override
    public List<AgentMemory> findRecallCandidates(String embeddingModel, int limit) {
        return agentMemoryMapper.selectRecallCandidates(embeddingModel, limit);
    }
}
