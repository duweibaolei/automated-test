package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.step.DeleteCaseStepCommand;
import com.dwl.service.test_management.application.service.CaseStepVersionRecorder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 删除用例步骤命令处理器
 * <p>
 * 流程：校验步骤归属 -> 逻辑删除 -> 剩余步骤连续重排 -> 推进用例版本并留一版快照
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除用例步骤命令处理器
        
        流程：校验步骤归属 -> 逻辑删除 -> 剩余步骤连续重排 -> 推进用例版本并留一版快照
        """)
public class DeleteCaseStepCommandHandler {

    private final TestCaseRepository testCaseRepository;
    private final CaseStepVersionRecorder caseStepVersionRecorder;

    /**
     * 处理删除用例步骤命令
     *
     * @param command 删除用例步骤命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteCaseStepCommand command) {
        CaseStep existing = testCaseRepository.findStep(command.getCaseId(), command.getStepId());
        if (Objects.isNull(existing)) {
            throw new BusinessException(ErrorCode.CASE_STEP_NOT_FOUND);
        }

        testCaseRepository.removeStep(command.getCaseId(), command.getStepId());
        List<Long> remainingIds = testCaseRepository.findSteps(command.getCaseId()).stream()
                .map(CaseStep::getId)
                .toList();
        testCaseRepository.reorderSteps(command.getCaseId(), remainingIds);

        caseStepVersionRecorder.record(command.getCaseId(), "删除步骤 " + existing.getStepOrder(),
                SecurityUtil.getCurrentUserId());
        log.info("用例步骤已删除：caseId={}，stepId={}", command.getCaseId(), command.getStepId());
    }
}
