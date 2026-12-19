package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.AssertType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.step.UpdateCaseStepCommand;
import com.dwl.service.test_management.application.service.CaseStepVersionRecorder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.ASSERT_TYPE_INVALID_MESSAGE_PREFIX;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.STEP_ACTION_TYPE_REQUIRED_MESSAGE;

/**
 * 更新用例步骤命令处理器
 * <p>
 * 流程：校验步骤归属 -> 覆盖字段 -> 更新落库 -> 推进用例版本并留一版快照；
 * 步骤顺序不在此变更
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新用例步骤命令处理器
        
        流程：校验步骤归属 -> 覆盖字段 -> 更新落库 -> 推进用例版本并留一版快照；步骤顺序不在此变更
        """)
public class UpdateCaseStepCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final CaseStepVersionRecorder caseStepVersionRecorder;

    /**
     * 处理更新用例步骤命令
     *
     * @param command 更新用例步骤命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateCaseStepCommand command) {
        CaseStep existing = testCaseRepository.findStep(command.getCaseId(), command.getStepId());
        if (Objects.isNull(existing)) {
            throw new BusinessException(ErrorCode.CASE_STEP_NOT_FOUND);
        }
        validateAction(command.getActionType(), command.getAssertType());

        BeanCopyUtils.copyInto(command, existing);
        testCaseRepository.updateStep(existing);

        caseStepVersionRecorder.record(command.getCaseId(), "更新步骤 " + existing.getStepOrder(),
                SecurityUtil.getCurrentUserId());
        log.info("用例步骤已更新：caseId={}，stepId={}", command.getCaseId(), command.getStepId());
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
