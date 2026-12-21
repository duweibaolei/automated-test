package com.dwl.dao.test_management.mapper.dataset;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import org.apache.ibatis.annotations.Mapper;

/**
 * 测试数据集 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface TestDataSetMapper extends BaseMapper<TestDataSet> {
}