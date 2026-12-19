package com.dwl.service.test_management.application.handler.dataset;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.repository.TestDataSetRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除测试数据集命令处理器
 * <p>
 * 逻辑删除：先校验数据集存在，再交由仓储执行 MyBatis-Plus 逻辑删除
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除测试数据集命令处理器
        
        逻辑删除：先校验数据集存在，再交由仓储执行 MyBatis-Plus 逻辑删除
        """)
public class DeleteTestDataSetCommandHandler {

    private final TestDataSetRepository testDataSetRepository;

    /**
     * 处理删除测试数据集命令
     *
     * @param id 数据集 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id) {
        TestDataSet testDataSet = testDataSetRepository.findById(id);
        if (Objects.isNull(testDataSet)) {
            throw new BusinessException(ErrorCode.DATA_SET_NOT_FOUND);
        }
        testDataSetRepository.deleteById(testDataSet.getId());
        log.info("测试数据集已逻辑删除：id={}，setName={}",
                testDataSet.getId(), testDataSet.getSetName());
    }
}
