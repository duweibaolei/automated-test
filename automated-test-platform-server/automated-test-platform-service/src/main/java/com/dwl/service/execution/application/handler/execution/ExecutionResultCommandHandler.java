package com.dwl.service.execution.application.handler.execution;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.result.ExecutionResultData;
import com.dwl.model.domain.execution.port.result.ExecutionResultPort;
import com.dwl.model.domain.execution.port.result.ExecutionStepData;
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.application.service.task.TestTaskProgressAggregator;
import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.ACCEPTABLE_STATUSES;
import static com.dwl.common.constant.execution.ExecutionConstant.TIMEOUT_RECOVERY_ERROR_MESSAGE;

/**
 * 执行结果受理命令处理器
 * <p>
 * 受理节点回传的执行结果：幂等落库执行记录与步骤结果，再交由进度聚合器重算进度与计数；
 * 全部执行记录进入终态后任务置 completed 或 failed 并发布 TaskCompletedEvent，
 * 未结束时按聚合器返回的剩余额度继续派发待执行记录。
 * 超时回收误判后真实终态结果迟到时，只覆盖扫描器写入的超时错误并重新收敛任务，
 * 非超时错误与已受理终态不覆盖；迟到结果不再安排重试，避免重复执行
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        执行结果受理命令处理器
        
        受理节点回传的执行结果：幂等落库执行记录与步骤结果，再交由进度聚合器重算进度与计数；全部执行记录进入终态后任务置 completed 或 failed 并发布 TaskCompletedEvent，未结束时按聚合器返回的剩余额度继续派发待执行记录。超时回收误判后真实终态结果迟到时，只覆盖扫描器写入的超时错误并重新收敛任务，非超时错误与已受理终态不覆盖；迟到结果不再安排重试，避免重复执行
        """)
public class ExecutionResultCommandHandler implements ExecutionResultPort {

    private final TaskExecutionRepository taskExecutionRepository;
    private final TestTaskRepository testTaskRepository;
    private final TestTaskProgressAggregator testTaskProgressAggregator;
    private final TaskExecutionDispatcher taskExecutionDispatcher;
    private final TaskExecutionDispatchPort taskExecutionDispatchPort;
    private final ExecutionProperties executionProperties;

    /**
     * 受理一条执行结果
     *
     * @param result 执行结果数据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(ExecutionResultData result) {
        AcceptableExecution acceptable = resolveAcceptableExecution(result);
        if (Objects.isNull(acceptable)) {
            return;
        }
        TaskExecution execution = acceptable.execution();
        if (!applyResultFields(execution, result)) {
            log.warn("执行结果已忽略，状态不受支持：executionId={}，status={}",
                    execution.getId(), result.status());
            return;
        }
        appendStepResults(execution, result);
        AcceptanceOutcome outcome = persistAcceptance(execution, acceptable.lateResult());
        if (!outcome.accepted()) {
            log.info("执行结果已忽略，消息重复投递：executionId={}", execution.getId());
            return;
        }
        if (outcome.lateResult()) {
            log.info("迟到真实结果已覆盖超时回收错误：executionId={}，status={}",
                    execution.getId(), execution.getStatus());
            convergeAfterLateResult(execution);
            return;
        }
        scheduleRetryIfNeeded(execution);
        int remainingSlots = testTaskProgressAggregator.aggregate(execution.getTaskId());
        if (remainingSlots > 0) {
            taskExecutionDispatcher.dispatchPending(execution.getTaskId(), remainingSlots);
        }
    }

    /**
     * 加载并判定执行记录是否可受理
     * <p>
     * 记录不存在、已结束或消息缺少执行记录 ID 时返回 null；
     * 命中超时回收错误时先清空扫描器写入的错误，供后续按真实终态覆盖
     *
     * @param result 执行结果数据
     * @return 可受理的执行记录；不可受理返回 null
     */
    private AcceptableExecution resolveAcceptableExecution(ExecutionResultData result) {
        if (Objects.isNull(result) || Objects.isNull(result.executionId())) {
            log.warn("执行结果缺少执行记录 ID，已忽略");
            return null;
        }
        TaskExecution execution = taskExecutionRepository.findById(result.executionId());
        if (Objects.isNull(execution)) {
            log.warn("执行结果已忽略，执行记录不存在：executionId={}", result.executionId());
            return null;
        }
        boolean lateResult = isTimeoutRecovered(execution);
        if (!lateResult && !ACCEPTABLE_STATUSES.contains(execution.getStatus())) {
            log.info("执行结果已忽略，执行记录已结束：executionId={}，status={}",
                    execution.getId(), execution.getStatus());
            return null;
        }
        if (lateResult) {
            // 超时回收误判后真实结果迟到：先清空扫描器写入的错误，再按节点真实终态覆盖
            execution.setErrorMessage(null);
            execution.setFailedStep(null);
        }
        return new AcceptableExecution(execution, lateResult);
    }

    /**
     * 按执行结果覆盖执行记录字段
     *
     * @param execution 执行记录
     * @param result    执行结果数据
     * @return 状态可识别并已应用返回 true
     */
    private boolean applyResultFields(TaskExecution execution, ExecutionResultData result) {
        if (Objects.nonNull(result.startTime())) {
            execution.setStartTime(result.startTime());
        }
        if (!applyTerminalStatus(execution, result)) {
            return false;
        }
        if (Objects.nonNull(result.endTime())) {
            execution.setEndTime(result.endTime());
        }
        if (Objects.nonNull(result.durationMs())) {
            execution.setDurationMs(result.durationMs());
        }
        execution.setVideoUrl(result.videoUrl());
        // 失败路径已由 fail 写入截图，其余终态在此补写，保证通过/错误/跳过也保留截图
        if (Objects.nonNull(result.screenshotUrl()) && Objects.isNull(execution.getScreenshotUrl())) {
            execution.setScreenshotUrl(result.screenshotUrl());
        }
        return true;
    }

    /**
     * 补写步骤结果
     * <p>
     * 已有步骤结果时跳过，保证重复投递不重复追加
     *
     * @param execution 执行记录
     * @param result    执行结果数据
     */
    private void appendStepResults(TaskExecution execution, ExecutionResultData result) {
        if (taskExecutionRepository.existsStepResult(execution.getId()) || Objects.isNull(result.steps())) {
            return;
        }
        for (ExecutionStepData step : result.steps()) {
            if (Objects.isNull(step)) {
                continue;
            }
            execution.addStepResult(step.stepOrder(), step.actionType(), step.assertType(),
                    step.assertPassed(), step.actualValue(), step.durationMs(),
                    step.errorMessage(), step.locatorUsed());
        }
    }

    /**
     * 按受理条件落库执行记录
     * <p>
     * 普通受理失败时按迟到受理条件再尝试一次：读取后到写入前记录可能刚被超时回收，
     * 命中说明是回收前发出的真实结果，不能当作重复投递丢弃
     *
     * @param execution  执行记录
     * @param lateResult 是否为超时回收后的迟到真实结果
     * @return 受理结果
     */
    private AcceptanceOutcome persistAcceptance(TaskExecution execution, boolean lateResult) {
        if (lateResult) {
            return new AcceptanceOutcome(taskExecutionRepository.acceptLateResult(execution), true);
        }
        if (taskExecutionRepository.acceptResult(execution)) {
            return new AcceptanceOutcome(true, false);
        }
        boolean lateAccepted = taskExecutionRepository.acceptLateResult(execution);
        return new AcceptanceOutcome(lateAccepted, lateAccepted);
    }

    /**
     * 迟到结果落库后重新收敛任务
     * <p>
     * 任务可能已被超时回收收敛为终态，聚合器会先重新打开再按真实执行记录重算；
     * 不安排重试，避免对已结束任务再次产生执行记录
     *
     * @param execution 已受理迟到结果的执行记录
     */
    private void convergeAfterLateResult(TaskExecution execution) {
        int remainingSlots = testTaskProgressAggregator.aggregateAfterLateResult(
                execution.getTaskId(), execution.getAttemptNo());
        if (remainingSlots > 0) {
            taskExecutionDispatcher.dispatchPending(execution.getTaskId(), remainingSlots);
        }
    }

    /**
     * 判断执行记录是否为超时回收扫描器写入的错误
     *
     * @param execution 执行记录
     * @return 超时回收错误返回 true
     */
    private boolean isTimeoutRecovered(TaskExecution execution) {
        return ExecutionTaskStatus.ERROR.getCode().equals(execution.getStatus())
                && TIMEOUT_RECOVERY_ERROR_MESSAGE.equals(execution.getErrorMessage());
    }

    /**
     * 失败或错误时按任务重试次数安排退避重试
     * <p>
     * 复用 `test_task.retry_count`: `retryIndex < retry_count` 时新建 retryIndex+1 的执行记录并延迟派发；
     * 已耗尽则向死信队列发通告，执行记录保持失败。重试记录无可用节点时置为 error 终态，
     * 避免任务永久停在 running
     *
     * @param execution 已受理终态的执行记录
     */
    private void scheduleRetryIfNeeded(TaskExecution execution) {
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

    /**
     * 应用终态并记录失败信息
     *
     * @param execution 执行记录
     * @param result    执行结果
     * @return 状态可识别返回 true
     */
    private boolean applyTerminalStatus(TaskExecution execution, ExecutionResultData result) {
        String status = result.status();
        if (ExecutionTaskStatus.PASSED.getCode().equals(status)) {
            execution.pass();
            return true;
        }
        if (ExecutionTaskStatus.FAILED.getCode().equals(status)) {
            execution.fail(result.failedStep(), result.errorMessage(), result.screenshotUrl());
            return true;
        }
        if (ExecutionTaskStatus.SKIPPED.getCode().equals(status)) {
            execution.skip();
            return true;
        }
        if (ExecutionTaskStatus.ERROR.getCode().equals(status)) {
            execution.error(result.errorMessage());
            return true;
        }
        return false;
    }

    /**
     * 可受理的执行记录
     *
     * @param execution  执行记录
     * @param lateResult 是否为超时回收后的迟到真实结果
     */
    private record AcceptableExecution(TaskExecution execution, boolean lateResult) {
    }

    /**
     * 受理结果
     *
     * @param accepted   是否受理成功
     * @param lateResult 是否按迟到结果受理
     */
    private record AcceptanceOutcome(boolean accepted, boolean lateResult) {
    }
}
