package com.dwl.model.domain.knowledge.repository;

import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Optional;

/**
 * 知识库仓储
 *
 * @Author ByDWL
 */
@Schema(description = "知识库仓储")
public interface KnowledgeBaseRepository {

    /**
     * 按 ID 查询
     *
     * @param id 知识库 ID
     * @return 知识库聚合根，不存在则返回 null
     */
    KnowledgeBase findById(Long id);

    /**
     * 按编码查询
     *
     * @param baseCode 知识库编码
     * @return 知识库可选值
     */
    Optional<KnowledgeBase> findByBaseCode(String baseCode);

    /**
     * 判断编码是否存在
     *
     * @param baseCode 知识库编码
     * @return 存在返回 true
     */
    boolean existsByBaseCode(String baseCode);

    /**
     * 查询全部知识库
     *
     * @return 知识库列表
     */
    List<KnowledgeBase> findAll();

    /**
     * 保存知识库
     *
     * @param knowledgeBase 知识库聚合根
     * @return 保存后的知识库
     */
    KnowledgeBase save(KnowledgeBase knowledgeBase);

    /**
     * 逻辑删除
     *
     * @param id 知识库 ID
     */
    void deleteById(Long id);
}
