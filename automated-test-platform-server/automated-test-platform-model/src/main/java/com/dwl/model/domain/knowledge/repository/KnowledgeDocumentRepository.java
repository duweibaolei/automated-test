package com.dwl.model.domain.knowledge.repository;

import com.dwl.model.domain.knowledge.aggregate.KnowledgeChunk;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeDocument;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Optional;

/**
 * 知识文档仓储
 *
 * @Author ByDWL
 */
@Schema(description = "知识文档仓储")
public interface KnowledgeDocumentRepository {

    /**
     * 按 ID 查询
     *
     * @param id 文档 ID
     * @return 文档聚合根，不存在则返回 null
     */
    KnowledgeDocument findById(Long id);

    /**
     * 按内容校验和查询
     *
     * @param baseId          知识库 ID
     * @param contentChecksum 内容校验和
     * @return 文档可选值
     */
    Optional<KnowledgeDocument> findByChecksum(Long baseId, String contentChecksum);

    /**
     * 在同一事务内保存文档与切片
     *
     * @param document 文档聚合根
     * @param chunks   切片列表
     * @return 保存后的文档
     */
    KnowledgeDocument saveWithChunks(KnowledgeDocument document, List<KnowledgeChunk> chunks);

    /**
     * 逻辑删除文档及其切片
     *
     * @param id 文档 ID
     */
    void deleteById(Long id);
}
