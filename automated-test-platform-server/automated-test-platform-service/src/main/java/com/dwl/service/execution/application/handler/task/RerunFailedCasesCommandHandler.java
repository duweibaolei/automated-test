package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.quality.infrastructure.acl.source.ExecutionAttemptSupport;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.command.rerun.RerunFailedCasesCommand;
import com.dwl.service.execution.application.handler.execution.TriggerTestTaskCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.FAILED_EXECUTION_STATUSES;
import static com.dwl.common.constant.execution.ExecutionConstant.TASK_STATUS_CONFLICT_MESSAGE;

/**
 * 重跑失败用例命令处理器
 * <p>
 * 流程：加载任务 -> 校验终态 -> 汇总当前执行次数下的失败用例 -> 重置为 pending 并递增执行次数
 * -> 仅触发这些用例 -> 新一轮完成时生成新报告。未传执行记录 ID 时按用例聚合重试记录并取
 * 最终一条，避免把已重试通过的用例再次纳入；传入时只取该记录对应的失败用例。
 * 无失败用例返回 3011
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        重跑失败用例命令处理器
        
        流程：加载任务 -> 校验终态 -> 汇总当前执行次数下的失败用例 -> 重置为 pending 并递增执行次数-> 仅触发这些用例 -> 新一轮完成时生成新报告。未传执行记录 ID 时按用例聚合重试记录并取最终一条，避免把已重试通过的用例再次纳入；传入时只取该记录对应的失败用例。无失败用例返回 3011
        """)
public class RerunFailedCasesCommandHandler {

    private final TestTaskRepository testTaskRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final TriggerTestTaskCommandHandler triggerTestTaskCommandHandler;

    /**
     * 处理重跑失败用例命令
     *
     * @param command 重跑失败用例命令
     * @return 任务 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(RerunFailedCasesCommand command) {
        TestTask task = testTaskRepository.findWithCaseRelationsById(command.getTaskId());
        if (Objects.isNull(task)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        if (!TestTask.rerunnableStatuses().contains(task.getStatus())) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    "仅已完成或执行失败的任务可重跑失败用例：" + task.getStatus());
        }
        List<Long> failedCaseIds = Objects.isNull(command.getExecutionId())
                ? failedCaseIds(task)
                : failedCaseIdOfExecution(task.getId(), command.getExecutionId());
        if (failedCaseIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_NO_FAILED_CASE);
        }
        task.prepareRerun();
        boolean updated = testTaskRepository.updateStatusIfCurrent(task, TestTask.rerunnableStatuses());
        if (!updated) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    TASK_STATUS_CONFLICT_MESSAGE);
        }
        triggerTestTaskCommandHandler.handle(TriggerTestTaskCommand.builder()
                .taskId(task.getId()).caseIds(failedCaseIds).build());
        log.info("测试任务失败用例重跑已发起：taskId={}，attemptNo={}，cases={}",
                task.getId(), task.getAttemptNo(), failedCaseIds);
        return task.getId();
    }

    /**
     * 汇总当前执行次数下最终失败的用例
     * <p>
     * 同一用例存在多条重试记录时取重试序号最大的一条作为最终结果，
     * 口径由 {@link ExecutionAttemptSupport#latestPerCase} 统一提供
     *
     * @param task 任务
     * @return 失败用例 ID 列表
     */
    private List<Long> failedCaseIds(TestTask task) {
        return ExecutionAttemptSupport.latestPerCase(
                        taskExecutionRepository.findByTaskIdAndAttemptNo(task.getId(),
                                        ExecutionAttemptSupport.attemptOf(task)).stream()
                                .filter(execution -> Objects.nonNull(execution.getCaseId())).toList(),
                        TaskExecution::getCaseId,
                        execution -> ExecutionAttemptSupport.retryIndexOf(execution.getRetryIndex()))
                .stream()
                .filter(execution -> FAILED_EXECUTION_STATUSES.contains(execution.getStatus()))
                .map(TaskExecution::getCaseId)
                .distinct()
                .toList();
    }

    /**
     * 取指定执行记录对应的失败用例
     *
     * @param taskId      任务 ID
     * @param executionId 执行记录 ID
     * @return 失败用例 ID 列表 (空表示该记录不是失败状态)
     */
    private List<Long> failedCaseIdOfExecution(Long taskId, Long executionId) {
        TaskExecution execution = taskExecutionRepository.findById(executionId);
        if (Objects.isNull(execution) || !Objects.equals(taskId, execution.getTaskId())) {
            throw new BusinessException(ErrorCode.EXECUTION_NOT_FOUND);
        }
        if (!FAILED_EXECUTION_STATUSES.contains(execution.getStatus()) || Objects.isNull(execution.getCaseId())) {
            return List.of();
        }
        return List.of(execution.getCaseId());
    }
}
