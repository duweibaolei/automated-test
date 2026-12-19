package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.model.domain.test_management.repository.TestDataSetRepository;
import com.dwl.service.test_management.application.command.testcase.dataset.BindCaseDataSetsCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 绑定用例测试数据集命令处理器
 * <p>
 * 流程：校验用例存在 -> 校验每个数据集存在 -> 仓储追加绑定 (幂等)
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        绑定用例测试数据集命令处理器
        
        流程：校验用例存在 -> 校验每个数据集存在 -> 仓储追加绑定 (幂等)
        """)
public class BindCaseDataSetsCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final TestDataSetRepository testDataSetRepository;

    /**
     * 处理绑定用例测试数据集命令
     *
     * @param command 绑定用例测试数据集命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(BindCaseDataSetsCommand command) {
        // 1. 用例必须存在
        if (Objects.isNull(testCaseRepository.findById(command.getCaseId()))) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        // 2. 逐个校验数据集存在，同一批次内去重
        Set<Long> dataSetIds = new LinkedHashSet<>(command.getDataSetIds());
        for (Long dataSetId : dataSetIds) {
            if (Objects.isNull(dataSetId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "数据集 ID 不能为空");
            }
            if (Objects.isNull(testDataSetRepository.findById(dataSetId))) {
                throw new BusinessException(ErrorCode.DATA_SET_NOT_FOUND);
            }
        }

        // 3. 仓储追加绑定，重复绑定幂等
        testCaseRepository.addDataSetRelations(command.getCaseId(), dataSetIds.stream().toList());
        log.info("用例数据集已绑定：caseId={}，dataSetIds={}", command.getCaseId(), dataSetIds);
    }
}
