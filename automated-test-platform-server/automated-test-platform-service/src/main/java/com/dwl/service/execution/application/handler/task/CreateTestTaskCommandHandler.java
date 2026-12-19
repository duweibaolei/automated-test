package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfoPort;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.service.test_management.application.service.testcase.support.TestCaseNoCollisionRetry;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.TASK_CASE_MISSING_MESSAGE_PREFIX;
import static com.dwl.common.constant.execution.ExecutionConstant.TASK_NO_CONFLICT_MESSAGE;

/**
 * 创建测试任务命令处理器
 * <p>
 * 流程：用例去重与存在性校验 -> 编号冲突重试 -> 聚合根工厂方法 -> 绑定用例 -> 仓储保存。
 * 取号与保存放在独立事务中执行，唯一键冲突上抛给事务外的重试器，每次尝试重新取号；
 * 业务规则位于聚合根内，Handler 只做编排，不直接操作 Mapper；创建不触发执行
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        创建测试任务命令处理器
        
        流程：用例去重与存在性校验 -> 编号冲突重试 -> 聚合根工厂方法 -> 绑定用例 -> 仓储保存。取号与保存放在独立事务中执行，唯一键冲突上抛给事务外的重试器，每次尝试重新取号；业务规则位于聚合根内，Handler 只做编排，不直接操作 Mapper；创建不触发执行
        """)
public class CreateTestTaskCommandHandler {

    private final TestTaskRepository testTaskRepository;
    private final TestCaseInfoPort testCaseInfoPort;
    private final TestCaseNoCollisionRetry caseNoCollisionRetry;
    private final IndependentTransactionExecutor independentTransactionExecutor;

    /**
     * 处理创建测试任务命令
     *
     * @param command 创建测试任务命令
     * @return 新任务 ID
     */
    public Long handle(CreateTestTaskCommand command) {
        // 1. 用例 ID 去重与空校验
        Set<Long> caseIds = new LinkedHashSet<>();
        if (Objects.nonNull(command.getCaseIds())) {
            command.getCaseIds().stream().filter(Objects::nonNull).forEach(caseIds::add);
        }
        if (caseIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_EMPTY);
        }

        // 2. 用例存在性校验 (disabled 用例允许入任务)
        List<TestCaseInfo> infos = testCaseInfoPort.findByIds(caseIds);
        Set<Long> existingIds = infos.stream().map(TestCaseInfo::id).collect(Collectors.toSet());
        List<Long> missingIds = caseIds.stream().filter(id -> !existingIds.contains(id)).toList();
        if (!missingIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_INVALID,
                    TASK_CASE_MISSING_MESSAGE_PREFIX + missingIds);
        }

        // 3. 每次尝试在独立事务中重新取号并保存，唯一键冲突由事务外重试器重试
        Long taskId = caseNoCollisionRetry.execute(
                () -> independentTransactionExecutor.execute(() -> createAndSave(command, caseIds)),
                ErrorCode.CONFLICT, TASK_NO_CONFLICT_MESSAGE);
        log.info("测试任务已创建：id={}，cases={}", taskId, caseIds.size());
        return taskId;
    }

    /**
     * 在独立事务中取号、创建聚合并保存
     *
     * @param command 创建测试任务命令
     * @param caseIds 去重后的用例 ID
     * @return 新任务 ID
     */
    private Long createAndSave(CreateTestTaskCommand command, Set<Long> caseIds) {
        String triggerSource = Objects.isNull(command.getTriggerSource())
                ? SourceType.MANUAL.getCode() : command.getTriggerSource();
        Long triggerUserId = SourceType.MANUAL.getCode().equals(triggerSource)
                ? SecurityUtil.getCurrentUserId() : null;
        String taskNo = testTaskRepository.nextTaskNo();
        TestTask testTask = TestTask.create(taskNo, command.getTaskName(), triggerSource, triggerUserId,
                command.getAnalysisId(), command.getEnvId(), command.getBrowserType(),
                command.getConcurrency(), command.getRetryCount(), command.getScheduleCron());
        testTask.replaceCases(new ArrayList<>(caseIds));
        testTaskRepository.save(testTask);
        log.info("测试任务已生成：id={}，taskNo={}，cases={}",
                testTask.getId(), testTask.getTaskNo(), caseIds.size());
        return testTask.getId();
    }
}
