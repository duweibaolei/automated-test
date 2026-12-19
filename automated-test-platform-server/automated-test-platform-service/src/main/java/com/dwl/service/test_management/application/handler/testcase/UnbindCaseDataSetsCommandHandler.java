package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.command.testcase.dataset.UnbindCaseDataSetsCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 解绑用例测试数据集命令处理器
 * <p>
 * 流程：校验用例存在 -> 单条解绑或清空全部
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        解绑用例测试数据集命令处理器
        
        流程：校验用例存在 -> 单条解绑或清空全部
        """)
public class UnbindCaseDataSetsCommandHandler {

    private final TestCaseRepository testCaseRepository;

    /**
     * 处理解绑用例测试数据集命令
     *
     * @param command 解绑用例测试数据集命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UnbindCaseDataSetsCommand command) {
        // 1. 用例必须存在
        if (Objects.isNull(testCaseRepository.findById(command.getCaseId()))) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        // 2. dataSetId 为空表示清空全部，否则只解绑指定数据集
        List<Long> dataSetIds = Objects.isNull(command.getDataSetId())
                ? List.of()
                : List.of(command.getDataSetId());
        testCaseRepository.removeDataSetRelations(command.getCaseId(), dataSetIds);
        log.info("用例数据集已解绑：caseId={}，dataSetId={}",
                command.getCaseId(), command.getDataSetId());
    }
}
