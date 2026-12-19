package com.dwl.model.domain.agent.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 记忆语义召回端口
 * <p>
 * 其他域只依赖此端口获取历史经验，不直接注入 Agent 记忆仓储或 Mapper；
 * 实现方在向量化或检索不可用时返回空列表，保证调用方可无感降级
 *
 * @Author ByDWL
 */
@Schema(description = """
        记忆语义召回端口
        
        其他域只依赖此端口获取历史经验，不直接注入 Agent 记忆仓储或 Mapper；
        实现方在向量化或检索不可用时返回空列表，保证调用方可无感降级
        """)
public interface AgentMemoryRecallPort {

    /**
     * 按查询文本语义召回记忆
     *
     * @param query 查询文本，空白时直接返回空列表
     * @param topK  返回条数上限，小于等于 0 时使用配置默认值
     * @return 命中片段，按相似度降序
     */
    List<AgentMemorySnippet> recall(String query, int topK);
}
