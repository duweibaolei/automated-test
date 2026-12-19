package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.AssertType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.step.CreateCaseStepCommand;
import com.dwl.service.test_management.application.service.CaseStepVersionRecorder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.ASSERT_TYPE_INVALID_MESSAGE_PREFIX;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.STEP_ACTION_TYPE_REQUIRED_MESSAGE;

/**
 * 新增用例步骤命令处理器
 * <p>
 * 流程：校验用例存在 -> 计算末尾顺序 -> 落库单个步骤 -> 推进用例版本并留一版快照
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        新增用例步骤命令处理器
        
        流程：校验用例存在 -> 计算末尾顺序 -> 落库单个步骤 -> 推进用例版本并留一版快照
        """)
public class CreateCaseStepCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final CaseStepVersionRecorder caseStepVersionRecorder;

    /**
     * 处理新增用例步骤命令
     *
     * @param command 新增用例步骤命令
     * @return 新步骤 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateCaseStepCommand command) {
        TestCase testCase = testCaseRepository.findById(command.getCaseId());
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        validateAction(command.getActionType(), command.getAssertType());

        List<CaseStep> existing = testCaseRepository.findSteps(command.getCaseId());
        int nextOrder = existing.stream()
                .map(CaseStep::getStepOrder)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0) + 1;

        CaseStep step = CaseStep.create(command.getCaseId(), nextOrder, command.getElementId(),
                command.getActionType(), command.getActionValue(), command.getAssertType(),
                command.getAssertValue(), command.getWaitTimeout());
        step.setDescription(command.getDescription());

        Long stepId = testCaseRepository.addStep(step);
        caseStepVersionRecorder.record(command.getCaseId(), "新增步骤 " + nextOrder,
                SecurityUtil.getCurrentUserId());
        log.info("用例步骤已创建：caseId={}，stepId={}，stepOrder={}",
                command.getCaseId(), stepId, nextOrder);
        return stepId;
    }

    /**
     * 校验动作与断言类型
     *
     * @param actionType 动作类型
     * @param assertType 断言类型
     */
    private void validateAction(String actionType, String assertType) {
        if (Objects.isNull(actionType) || actionType.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, STEP_ACTION_TYPE_REQUIRED_MESSAGE);
        }
        if (Objects.nonNull(assertType) && !AssertType.exists(assertType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, ASSERT_TYPE_INVALID_MESSAGE_PREFIX + assertType);
        }
    }
}
