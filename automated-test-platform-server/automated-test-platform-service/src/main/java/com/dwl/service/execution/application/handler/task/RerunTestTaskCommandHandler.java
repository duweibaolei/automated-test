package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.command.rerun.RerunTestTaskCommand;
import com.dwl.service.execution.application.handler.execution.TriggerTestTaskCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.TASK_STATUS_CONFLICT_MESSAGE;

/**
 * 重新执行测试任务命令处理器
 * <p>
 * 流程：加载任务 -> 校验终态（completed/failed） -> 重置为 pending 并递增执行次数
 * -> 条件更新 -> 复用触发流程生成新一轮执行记录。历史执行记录与报告全部保留，
 * 新一轮完成时会生成新报告
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        重新执行测试任务命令处理器
        
        流程：加载任务 -> 校验终态（completed/failed） -> 重置为 pending 并递增执行次数-> 条件更新 -> 复用触发流程生成新一轮执行记录。历史执行记录与报告全部保留，新一轮完成时会生成新报告
        """)
public class RerunTestTaskCommandHandler {

    private final TestTaskRepository testTaskRepository;
    private final TriggerTestTaskCommandHandler triggerTestTaskCommandHandler;

    /**
     * 处理重新执行测试任务命令
     *
     * @param command 重新执行测试任务命令
     * @return 任务 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(RerunTestTaskCommand command) {
        TestTask task = testTaskRepository.findWithCaseRelationsById(command.getTaskId());
        if (Objects.isNull(task)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        List<Long> caseIds = task.getCaseRelations().stream()
                .map(TaskCaseRelation::getCaseId)
                .distinct()
                .toList();
        task.prepareRerun();
        boolean updated = testTaskRepository.updateStatusIfCurrent(task, TestTask.rerunnableStatuses());
        if (!updated) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    TASK_STATUS_CONFLICT_MESSAGE);
        }
        if (caseIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_EMPTY);
        }
        triggerTestTaskCommandHandler.handle(TriggerTestTaskCommand.builder()
                .taskId(task.getId()).build());
        log.info("测试任务重跑已发起：taskId={}，attemptNo={}，cases={}",
                task.getId(), task.getAttemptNo(), caseIds.size());
        return task.getId();
    }
}
