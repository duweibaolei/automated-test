package com.dwl.model.domain.test_management.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 测试数据集仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层。
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试数据集仓储接口
        
        定义在领域层，实现在基础设施层。
        """)
public interface TestDataSetRepository extends Repository<TestDataSet, Long> {

    /**
     * 查询全部测试数据集（按创建时间倒序）
     *
     * @return 测试数据集列表
     */
    List<TestDataSet> findAll();
}
