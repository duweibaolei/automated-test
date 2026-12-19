package com.dwl.service.test_management.application.handler.dataset;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.test_management.mapper.dataset.TestDataSetMapper;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.service.test_management.application.assembler.TestDataSetVoAssembler;
import com.dwl.service.test_management.application.vo.dataset.TestDataSetVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 测试数据集列表查询处理器
 * <p>
 * CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        测试数据集列表查询处理器
        
        CQRS 读操作，直接使用本域 Mapper 组装 VO，不经过领域模型
        """)
public class TestDataSetListQueryHandler {

    private final TestDataSetMapper testDataSetMapper;

    /**
     * 处理测试数据集列表查询
     *
     * @return 测试数据集列表
     */
    public List<TestDataSetVO> handle() {
        List<TestDataSet> dataSets = testDataSetMapper.selectList(
                new LambdaQueryWrapper<TestDataSet>().orderByDesc(TestDataSet::getCreatedAt));
        return dataSets.stream().map(TestDataSetVoAssembler::toVO).toList();
    }
}
