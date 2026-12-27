package com.dwl.service.execution.application.handler.execution.retry;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.config.ExecutionProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 执行结果重试调度器
 * <p>
 * 失败或错误时按任务重试次数安排退避重试；重试记录无可用节点时置为 error 终态，
 * 避免任务永久停在 running
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutionRetryScheduler {

    /** 协作依赖：{@link TaskExecutionRepository} */
    private final TaskExecutionRepository taskExecutionRepository;
    /** 协作依赖：{@link TestTaskRepository} */
    private final TestTaskRepository testTaskRepository;
    /** 协作依赖：{@link TaskExecutionDispatcher} */
    private final TaskExecutionDispatcher taskExecutionDispatcher;
    /** 协作依赖：{@link TaskExecutionDispatchPort} */
    private final TaskExecutionDispatchPort taskExecutionDispatchPort;
    /** 协作依赖：{@link ExecutionProperties} */
    private final ExecutionProperties executionProperties;

    /**
     * 失败或错误时按任务重试次数安排退避重试
     * <p>
     * 复用 `test_task.retry_count`: `retryIndex < retry_count` 时新建 retryIndex+1 的执行记录并延迟派发；
     * 已耗尽则向死信队列发通告，执行记录保持失败
     *
     * @param execution 已受理终态的执行记录
     */
    public void scheduleIfNeeded(TaskExecution execution) {
        if (!isRetryable(execution.getStatus())) {
            return;
        }
        TestTask testTask = testTaskRepository.findById(execution.getTaskId());
        if (Objects.isNull(testTask)
                || !ExecutionTaskStatus.RUNNING.getCode().equals(testTask.getStatus())) {
            return;
        }
        int retryCount = Objects.isNull(testTask.getRetryCount()) ? 0 : testTask.getRetryCount();
        int retryIndex = Objects.isNull(execution.getRetryIndex()) ? 0 : execution.getRetryIndex();
        if (retryIndex >= retryCount) {
            taskExecutionDispatchPort.reportRetryExhausted(
                    testTask.getId(), execution.getId(), retryIndex);
            return;
        }
        TaskExecution retry = TaskExecution.create(
                execution.getTaskId(), execution.getCaseId(), null, retryIndex + 1);
        // 重试记录继承原执行次数，避免重跑后的重试被计入其他轮次
        retry.setAttemptNo(execution.getAttemptNo());
        taskExecutionRepository.save(retry);
        try {
            if (!taskExecutionDispatcher.dispatchRetry(
                    testTask.getId(), retry.getId(), backoffMillis(retryIndex))) {
                retry.error("无可用执行节点，重试未派发");
                taskExecutionRepository.save(retry);
            }
        } catch (RuntimeException e) {
            log.warn("重试派发失败：executionId={}，retryIndex={}",
                    execution.getId(), retryIndex + 1, e);
            retry.error("重试派发失败：" + e.getMessage());
            taskExecutionRepository.save(retry);
        }
    }

    /**
     * 判断执行记录是否需要重试
     *
     * @param status 执行状态
     * @return 失败或错误返回 true
     */
    private boolean isRetryable(String status) {
        return ExecutionTaskStatus.FAILED.getCode().equals(status)
                || ExecutionTaskStatus.ERROR.getCode().equals(status);
    }

    /**
     * 计算退避毫秒数
     * <p>
     * 指数退避：base * 2^retryIndex，上限 retryBackoffMaxMs
     *
     * @param retryIndex 刚失败的重试序号
     * @return 退避毫秒数
     */
    private long backoffMillis(int retryIndex) {
        int shift = Math.min(Math.max(retryIndex, 0), 20);
        long baseMs = executionProperties.getRetryBackoffBaseMs();
        long maxMs = executionProperties.getRetryBackoffMaxMs();
        long delay = baseMs << shift;
        return delay <= 0 ? maxMs : Math.min(delay, maxMs);
    }
}