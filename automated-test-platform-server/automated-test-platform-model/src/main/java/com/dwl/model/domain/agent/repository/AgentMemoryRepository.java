package com.dwl.model.domain.agent.repository;

import com.dwl.model.domain.agent.aggregate.AgentMemory;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Optional;

/**
 * Agent 长期记忆仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；提供记忆聚合根的保存与按去重键查询
 *
 * @Author ByDWL
 */
@Schema(description = """
        Agent 长期记忆仓储接口
        
        定义在领域层，实现在基础设施层；提供记忆聚合根的保存与按去重键查询
        """)
public interface AgentMemoryRepository {

    /**
     * 批量保存记忆
     *
     * @param memories 记忆列表，空列表直接忽略
     */
    void saveAll(List<AgentMemory> memories);

    /**
     * 按去重键查询记忆
     * <p>
     * 去重键为 (sourceType，patternKey)；命中多条时返回最近更新的一条
     *
     * @param sourceType 来源类型
     * @param patternKey 模式键
     * @return 命中的记忆
     */
    Optional<AgentMemory> findOne(String sourceType, String patternKey);

    /**
     * 保存单条记忆 (新增或更新)
     *
     * @param memory 记忆聚合根
     * @return 保存后的记忆
     */
    AgentMemory save(AgentMemory memory);

    /**
     * 更新记忆向量字段
     * <p>
     * 供事务提交后异步补算向量使用，只更新向量模型、维度、向量与内容校验和
     *
     * @param memory 已含向量的记忆
     */
    void updateEmbedding(AgentMemory memory);

    /**
     * 查询语义召回候选
     *
     * @param embeddingModel 向量模型，为空表示不限模型
     * @param limit          候选数量上限
     * @return 已向量化的记忆，按命中次数与更新时间降序
     */
    List<AgentMemory> findRecallCandidates(String embeddingModel, int limit);
}
