package com.dwl.dao.knowledge.infrastructure.repository;

import com.dwl.dao.common.repository.MyBatisAggregateRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.knowledge.mapper.KnowledgeChunkMapper;
import com.dwl.dao.knowledge.mapper.KnowledgeDocumentMapper;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeChunk;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeDocument;
import com.dwl.model.domain.knowledge.repository.KnowledgeDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 知识文档仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 KnowledgeDocumentRepository 接口。
 * 文档与切片在同一事务内写入；切片按（文档 ID、序号）复用或复活，多出的行逻辑删除。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class KnowledgeDocumentRepositoryImpl extends MyBatisAggregateRepository<KnowledgeDocument, Long, KnowledgeDocumentMapper> implements KnowledgeDocumentRepository {

    /** 协作依赖：{@link KnowledgeDocumentMapper} */
    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    /** 协作依赖：{@link KnowledgeChunkMapper} */
    private final KnowledgeChunkMapper knowledgeChunkMapper;

    /**
     * 根据 ID 查找知识文档
     *
     * @param id 文档 ID
     * @return 文档聚合根，未找到返回 null
     */

    /**
     * 根据知识库 ID 与内容校验和查找文档
     *
     * @param baseId          知识库 ID
     * @param contentChecksum 内容校验和
     * @return 文档可选值
     */
    @Override
    public Optional<KnowledgeDocument> findByChecksum(Long baseId, String contentChecksum) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getBaseId, baseId)
                .eq(KnowledgeDocument::getContentChecksum, contentChecksum);
        return Optional.ofNullable(knowledgeDocumentMapper.selectOne(wrapper));
    }

    /**
     * 保存文档及其切片集合（同一事务内写入）
     *
     * @param document 文档聚合根
     * @param chunks   切片集合
     * @return 保存后的文档
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeDocument saveWithChunks(KnowledgeDocument document, List<KnowledgeChunk> chunks) {
        knowledgeDocumentMapper.insertOrUpdate(document);

        // 复用同序号的切片行，保证函数唯一键不冲突
        Map<Integer, KnowledgeChunk> existing = knowledgeChunkMapper
                .selectAllByDocIdIncludingDeleted(document.getId())
                .stream()
                .collect(Collectors.toMap(KnowledgeChunk::getChunkIndex, Function.identity(),
                        (left, right) -> left));

        Set<Integer> writtenIndexes = chunks.stream()
                .map(KnowledgeChunk::getChunkIndex)
                .collect(Collectors.toSet());
        for (KnowledgeChunk chunk : chunks) {
            chunk.setDocId(document.getId());
            chunk.setBaseId(document.getBaseId());
            KnowledgeChunk previous = existing.get(chunk.getChunkIndex());
            if (Objects.isNull(previous)) {
                knowledgeChunkMapper.insert(chunk);
            } else {
                chunk.setId(previous.getId());
                knowledgeChunkMapper.refreshById(chunk);
            }
        }
        existing.values().stream()
                .filter(previous -> !writtenIndexes.contains(previous.getChunkIndex()))
                .forEach(previous -> knowledgeChunkMapper.deleteById(previous.getId()));

        log.info("知识文档已保存：docId={}，chunkCount={}", document.getId(), chunks.size());
        return document;
    }

    /**
     * 根据 ID 删除文档及其切片
     *
     * @param id 文档 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        knowledgeDocumentMapper.deleteById(id);
        knowledgeChunkMapper.delete(new LambdaQueryWrapper<KnowledgeChunk>()
                .eq(KnowledgeChunk::getDocId, id));
    }

    /**
     * 获取 MyBatis-Plus 映射器
     *
     * @return KnowledgeDocumentMapper 映射器
     */
    @Override
    protected KnowledgeDocumentMapper mapper() {
        return knowledgeDocumentMapper;
    }
}
