package com.dwl.dao.test_management.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.test_management.mapper.dataset.TestDataSetMapper;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.repository.TestDataSetRepository;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = """
        测试数据集仓储实现
        
        基础设施层，实现领域层的 TestDataSetRepository。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class TestDataSetRepositoryImpl implements TestDataSetRepository {

    private final TestDataSetMapper testDataSetMapper;

    /**
     * 根据 ID 查找测试数据集
     *
     * @param id 数据集 ID
     * @return 测试数据集，未找到返回 null
     */
    @Override
    public TestDataSet findById(Long id) {
        return testDataSetMapper.selectById(id);
    }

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
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        testDataSetMapper.deleteById(id);
    }

    /**
     * 判断测试数据集是否存在
     *
     * @param id 数据集 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return testDataSetMapper.exists(new LambdaQueryWrapper<TestDataSet>().eq(TestDataSet::getId, id));
    }
}
