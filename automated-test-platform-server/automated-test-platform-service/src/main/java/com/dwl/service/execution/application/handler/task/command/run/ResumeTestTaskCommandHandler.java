package com.dwl.service.execution.application.handler.task.command.run;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.ResumeTestTaskCommand;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.application.service.task.TestTaskProgressAggregator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.execution.ExecutionConstant.TASK_STATUS_CONFLICT_MESSAGE;

/**
 * 恢复测试任务命令处理器
 * <p>
 * 仅 paused 可恢复；恢复后先聚合一次任务进度 (回收暂停期间回传的结果)，
 * 再按剩余并发额度补派发未派发的执行记录
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResumeTestTaskCommandHandler {

    /** 协作依赖：{@link TestTaskRepository} */
    private final TestTaskRepository testTaskRepository;
    /** 协作依赖：{@link TestTaskProgressAggregator} */
    private final TestTaskProgressAggregator testTaskProgressAggregator;
    /** 协作依赖：{@link TaskExecutionDispatcher} */
    private final TaskExecutionDispatcher taskExecutionDispatcher;

    /**
     * 处理恢复测试任务命令
     *
     * @param command 恢复测试任务命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(ResumeTestTaskCommand command) {
        TestTask testTask = testTaskRepository.findById(command.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        testTask.resume();
        boolean updated = testTaskRepository.updateStatusIfCurrent(testTask,
                Set.of(ExecutionTaskStatus.PAUSED.getCode()));
        if (!updated) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED, TASK_STATUS_CONFLICT_MESSAGE);
        }
        int remainingSlots = testTaskProgressAggregator.aggregate(testTask.getId());
        int dispatched = remainingSlots > 0
                ? taskExecutionDispatcher.dispatchPending(testTask, remainingSlots) : 0;
        log.info("测试任务已恢复：id={}，taskNo={}，dispatched={}", testTask.getId(),
                testTask.getTaskNo(), dispatched);
    }
}
