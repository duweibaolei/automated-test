package com.dwl.service.execution.application.handler.execution.command;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.port.result.ExecutionResultData;
import com.dwl.model.domain.execution.port.result.ExecutionResultPort;
import com.dwl.model.domain.execution.port.result.ExecutionStepData;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.service.execution.application.handler.execution.retry.ExecutionRetryScheduler;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.application.service.task.TestTaskProgressAggregator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.ACCEPTABLE_STATUSES;
import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_RESULT_URL_MAX_LENGTH;
import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_STEP_ACTION_TYPE_MAX_LENGTH;
import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_STEP_ACTUAL_VALUE_MAX_LENGTH;
import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_STEP_ASSERT_TYPE_MAX_LENGTH;
import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_STEP_ERROR_MESSAGE_MAX_LENGTH;
import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_STEP_LOCATOR_USED_MAX_LENGTH;
import static com.dwl.common.constant.execution.ExecutionConstant.TIMEOUT_RECOVERY_ERROR_MESSAGE;
import static com.dwl.common.util.text.TextUtils.trimAndTruncate;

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
public class ExecutionResultCommandHandler implements ExecutionResultPort {

    /** 协作依赖：{@link TaskExecutionRepository} */
    private final TaskExecutionRepository taskExecutionRepository;
    /** 协作依赖：{@link TestTaskProgressAggregator} */
    private final TestTaskProgressAggregator testTaskProgressAggregator;
    /** 协作依赖：{@link TaskExecutionDispatcher} */
    private final TaskExecutionDispatcher taskExecutionDispatcher;
    /** 协作依赖：{@link ExecutionRetryScheduler} */
    private final ExecutionRetryScheduler executionRetryScheduler;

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
        executionRetryScheduler.scheduleIfNeeded(execution);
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
        execution.setVideoUrl(trimAndTruncate(result.videoUrl(), EXECUTION_RESULT_URL_MAX_LENGTH));
        // 失败路径已由 fail 写入截图，其余终态在此补写，保证通过/错误/跳过也保留截图
        if (Objects.nonNull(result.screenshotUrl()) && Objects.isNull(execution.getScreenshotUrl())) {
            execution.setScreenshotUrl(trimAndTruncate(result.screenshotUrl(), EXECUTION_RESULT_URL_MAX_LENGTH));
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
            execution.addStepResult(step.stepOrder(),
                    trimAndTruncate(step.actionType(), EXECUTION_STEP_ACTION_TYPE_MAX_LENGTH),
                    trimAndTruncate(step.assertType(), EXECUTION_STEP_ASSERT_TYPE_MAX_LENGTH),
                    step.assertPassed(),
                    trimAndTruncate(step.actualValue(), EXECUTION_STEP_ACTUAL_VALUE_MAX_LENGTH),
                    step.durationMs(),
                    trimAndTruncate(step.errorMessage(), EXECUTION_STEP_ERROR_MESSAGE_MAX_LENGTH),
                    trimAndTruncate(step.locatorUsed(), EXECUTION_STEP_LOCATOR_USED_MAX_LENGTH));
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
            execution.fail(result.failedStep(), result.errorMessage(),
                    trimAndTruncate(result.screenshotUrl(), EXECUTION_RESULT_URL_MAX_LENGTH));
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
