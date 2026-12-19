package com.dwl.model.domain.knowledge.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 知识检索端口
 * <p>
 * 其他域只依赖此端口获取语义检索结果，不直接注入知识库仓储或 Mapper
 *
 * @Author ByDWL
 */
@Schema(description = """
        知识检索端口
        
        其他域只依赖此端口获取语义检索结果，不直接注入知识库仓储或 Mapper
        """)
public interface KnowledgeSearchPort {

    /**
     * 在指定知识库内检索
     *
     * @param knowledgeBaseId 知识库 ID，为空表示全部启用知识库
     * @param query           查询文本
     * @param topK            返回条数上限，小于等于 0 时使用配置默认值
     * @return 命中切片列表，按相似度降序
     */
    List<KnowledgeSnippet> search(Long knowledgeBaseId, String query, int topK);
}
