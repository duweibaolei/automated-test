package com.dwl.dao.test_management.infrastructure.repository;

import com.dwl.dao.common.repository.MyBatisAggregateRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.dataset.TestDataSetMapper;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.repository.TestDataSetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 测试数据集仓储实现
 * <p>
 * 基础设施层，实现领域层的 TestDataSetRepository。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class TestDataSetRepositoryImpl extends MyBatisAggregateRepository<TestDataSet, Long, TestDataSetMapper> implements TestDataSetRepository {

    /** 协作依赖：{@link TestDataSetMapper} */
    private final TestDataSetMapper testDataSetMapper;

    /**
     * 根据 ID 查找测试数据集
     *
     * @param id 数据集 ID
     * @return 测试数据集，未找到返回 null
     */

    /**
     * 查询全部测试数据集（按创建时间倒序）
     *
     * @return 测试数据集列表
     */
    @Override
    public List<TestDataSet> findAll() {
        return testDataSetMapper.selectList(
                new LambdaQueryWrapper<TestDataSet>().orderByDesc(TestDataSet::getCreatedAt));
    }

    /**
     * 保存测试数据集（新增或更新）
     *
     * @param testDataSet 测试数据集聚合根
     * @return 保存后的测试数据集
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TestDataSet save(TestDataSet testDataSet) {
        if (!testDataSetMapper.insertOrUpdate(testDataSet)) {
            throw new BusinessException(ErrorCode.DATA_SET_NOT_FOUND);
        }
        return testDataSet;
    }

    /**
     * 根据 ID 删除测试数据集（逻辑删除）
     *
     * @param id 数据集 ID
     */

    /**
     * 判断测试数据集是否存在
     *
     * @param id 数据集 ID
     * @return 存在返回 true
     */

    /**
     * 获取 MyBatis-Plus 映射器
     *
     * @return TestDataSetMapper 映射器
     */
    @Override
    protected TestDataSetMapper mapper() {
        return testDataSetMapper;
    }
}
