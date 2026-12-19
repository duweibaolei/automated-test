package com.dwl.dao.test_management.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.tag.CaseTagMapper;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 用例标签仓储实现
 * <p>
 * 基础设施层，实现领域层的 CaseTagRepository。
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例标签仓储实现
        
        基础设施层，实现领域层的 CaseTagRepository。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class CaseTagRepositoryImpl implements CaseTagRepository {

    private final CaseTagMapper caseTagMapper;

    /**
     * 根据 ID 查找用例标签
     *
     * @param id 标签 ID
     * @return 用例标签，未找到返回 null
     */
    @Override
    public CaseTag findById(Long id) {
        return caseTagMapper.selectById(id);
    }

    /**
     * 查询全部用例标签（按创建时间倒序）
     *
     * @return 用例标签列表
     */
    @Override
    public List<CaseTag> findAll() {
        return caseTagMapper.selectList(
                new LambdaQueryWrapper<CaseTag>().orderByDesc(CaseTag::getCreatedAt));
    }

    /**
     * 保存用例标签（新增或更新）
     *
     * @param caseTag 用例标签聚合根
     * @return 保存后的用例标签
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CaseTag save(CaseTag caseTag) {
        if (!caseTagMapper.insertOrUpdate(caseTag)) {
            throw new BusinessException(ErrorCode.TAG_NOT_FOUND);
        }
        return caseTag;
    }

    /**
     * 根据 ID 删除用例标签（逻辑删除）
     *
     * @param id 标签 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        caseTagMapper.deleteById(id);
    }

    /**
     * 判断用例标签是否存在
     *
     * @param id 标签 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return caseTagMapper.exists(new LambdaQueryWrapper<CaseTag>().eq(CaseTag::getId, id));
    }

    /**
     * 判断标签名称是否存在
     *
     * @param tagName 标签名称
     * @return 存在返回 true
     */
    @Override
    public boolean existsByTagName(String tagName) {
        Long count = caseTagMapper.selectCount(
                new LambdaQueryWrapper<CaseTag>().eq(CaseTag::getTagName, tagName));
        return Objects.nonNull(count) && count > 0;
    }
}
