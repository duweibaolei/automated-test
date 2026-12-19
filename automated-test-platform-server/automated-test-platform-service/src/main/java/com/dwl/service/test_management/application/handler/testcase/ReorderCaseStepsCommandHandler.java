package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.step.ReorderCaseStepsCommand;
import com.dwl.service.test_management.application.service.CaseStepVersionRecorder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 用例步骤排序命令处理器
 * <p>
 * 流程：校验用例存在 -> 校验请求为该用例步骤的完整排列 -> 按列表下标重排 ->
 * 推进用例版本并留一版快照
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        用例步骤排序命令处理器
        
        流程：校验用例存在 -> 校验请求为该用例步骤的完整排列 -> 按列表下标重排 ->推进用例版本并留一版快照
        """)
public class ReorderCaseStepsCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final CaseStepVersionRecorder caseStepVersionRecorder;

    /**
     * 处理用例步骤排序命令
     *
     * @param command 用例步骤排序命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(ReorderCaseStepsCommand command) {
        TestCase testCase = testCaseRepository.findById(command.getCaseId());
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        Set<Long> currentIds = new HashSet<>();
        for (CaseStep step : testCaseRepository.findSteps(command.getCaseId())) {
            currentIds.add(step.getId());
        }
        List<Long> requestedIds = command.getStepIds();
        boolean hasNullId = requestedIds.stream().anyMatch(Objects::isNull);
        Set<Long> requestedSet = new HashSet<>(requestedIds);
        if (hasNullId
                || requestedSet.size() != requestedIds.size()
                || !currentIds.equals(requestedSet)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "步骤 ID 列表必须完整覆盖当前步骤且不能重复");
        }

        testCaseRepository.reorderSteps(command.getCaseId(), requestedIds);
        caseStepVersionRecorder.record(command.getCaseId(), "调整步骤顺序",
                SecurityUtil.getCurrentUserId());
        log.info("用例步骤已重新排序：caseId={}，stepIds={}", command.getCaseId(), requestedIds);
    }
}
