package com.dwl.dao.knowledge.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.knowledge.mapper.KnowledgeBaseMapper;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import com.dwl.model.domain.knowledge.repository.KnowledgeBaseRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 知识库仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 KnowledgeBaseRepository 接口。
 *
 * @Author ByDWL
 */
@Schema(description = """
        知识库仓储实现
        
        基础设施层，实现领域层定义的 KnowledgeBaseRepository 接口。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class KnowledgeBaseRepositoryImpl implements KnowledgeBaseRepository {

    private final KnowledgeBaseMapper knowledgeBaseMapper;

    /**
     * 根据 ID 查找知识库
     *
     * @param id 知识库 ID
     * @return 知识库聚合根，未找到返回 null
     */
    @Override
    public KnowledgeBase findById(Long id) {
        return knowledgeBaseMapper.selectById(id);
    }

    /**
     * 根据编码查找知识库
     *
     * @param baseCode 知识库编码
     * @return 知识库可选值
     */
    @Override
    public Optional<KnowledgeBase> findByBaseCode(String baseCode) {
        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getBaseCode, baseCode);
        return Optional.ofNullable(knowledgeBaseMapper.selectOne(wrapper));
    }

    /**
     * 判断知识库编码是否存在
     *
     * @param baseCode 知识库编码
     * @return 存在返回 true
     */
    @Override
    public boolean existsByBaseCode(String baseCode) {
        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getBaseCode, baseCode);
        return knowledgeBaseMapper.exists(wrapper);
    }

    /**
     * 查询全部知识库，按创建时间倒序
     *
     * @return 知识库列表
     */
    @Override
    public List<KnowledgeBase> findAll() {
        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<KnowledgeBase>()
                .orderByDesc(KnowledgeBase::getCreatedAt);
        return knowledgeBaseMapper.selectList(wrapper);
    }

    /**
     * 保存知识库（新增或更新）
     *
     * @param knowledgeBase 知识库聚合根
     * @return 保存后的知识库
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeBase save(KnowledgeBase knowledgeBase) {
        knowledgeBaseMapper.insertOrUpdate(knowledgeBase);
        return knowledgeBase;
    }

    /**
     * 根据 ID 删除知识库
     *
     * @param id 知识库 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        knowledgeBaseMapper.deleteById(id);
    }
}
