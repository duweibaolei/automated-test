package com.dwl.service.execution.application.handler.execution;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.port.result.ExecutionResultData;
import com.dwl.model.domain.execution.port.result.ExecutionStepData;
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.handler.execution.retry.ExecutionRetryScheduler;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.application.service.task.TestTaskProgressAggregator;
import com.dwl.service.execution.config.ExecutionProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.dwl.common.constant.execution.ExecutionConstant.TIMEOUT_RECOVERY_ERROR_MESSAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.dwl.service.execution.application.handler.execution.command.ExecutionResultCommandHandler;

/**
 * 执行结果受理幂等测试
 * <p>
 * 覆盖节点重复投递结果时后端终态忽略与条件更新兜底，防止状态回退和重复聚合
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class ExecutionResultCommandHandlerTest {

    private static final Long EXECUTION_ID = 100L;
    private static final Long TASK_ID = 1L;

    @Mock
    private TaskExecutionRepository taskExecutionRepository;

    @Mock
    private TestTaskRepository testTaskRepository;

    @Mock
    private TestTaskProgressAggregator testTaskProgressAggregator;

    @Mock
    private TaskExecutionDispatcher taskExecutionDispatcher;

    @Mock
    private ExecutionRetryScheduler executionRetryScheduler;

    @Mock
    private TaskExecutionDispatchPort taskExecutionDispatchPort;

    @Mock
    private ExecutionProperties executionProperties;

    @InjectMocks
    private ExecutionResultCommandHandler handler;

    /**
     * 已通过后收到错误结果应被忽略，不覆盖终态也不重复聚合
     */
    @Test
    void shouldIgnoreErrorResultWhenExecutionAlreadyPassed() {
        TaskExecution passed = executionWithStatus(ExecutionTaskStatus.PASSED.getCode());
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(passed);

        handler.accept(result(ExecutionTaskStatus.ERROR, "节点重发的执行异常"));

        assertThat(passed.getStatus()).isEqualTo(ExecutionTaskStatus.PASSED.getCode());
        assertThat(passed.getErrorMessage()).isNull();
        verify(taskExecutionRepository, never()).acceptResult(any());
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 已错误后收到通过结果应被忽略，不允许终态回退
     */
    @Test
    void shouldIgnorePassedResultWhenExecutionAlreadyError() {
        TaskExecution error = executionWithStatus(ExecutionTaskStatus.ERROR.getCode());
        error.setErrorMessage("执行超时");
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(error);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        assertThat(error.getStatus()).isEqualTo(ExecutionTaskStatus.ERROR.getCode());
        assertThat(error.getErrorMessage()).isEqualTo("执行超时");
        verify(taskExecutionRepository, never()).acceptResult(any());
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 条件更新影响 0 行说明已被其他投递受理，应跳过聚合与派发
     */
    @Test
    void shouldIgnoreDuplicateDeliveryWhenConditionalUpdateFails() {
        TaskExecution running = executionWithStatus(ExecutionTaskStatus.RUNNING.getCode());
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(running);
        when(taskExecutionRepository.acceptResult(running)).thenReturn(false);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        verify(taskExecutionRepository, times(1)).acceptResult(running);
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 两次重复投递并发读到 running 快照时只允许一次受理与一次聚合
     */
    @Test
    void shouldProcessOnlyOnceWhenDuplicateResultsRace() {
        TaskExecution firstSnapshot = executionWithStatus(ExecutionTaskStatus.RUNNING.getCode());
        TaskExecution secondSnapshot = executionWithStatus(ExecutionTaskStatus.RUNNING.getCode());
        when(taskExecutionRepository.findById(EXECUTION_ID))
                .thenReturn(firstSnapshot, secondSnapshot);
        when(taskExecutionRepository.acceptResult(any())).thenReturn(true, false);
        when(testTaskProgressAggregator.aggregate(TASK_ID)).thenReturn(0);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));
        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        verify(taskExecutionRepository, times(2)).acceptResult(any());
        verify(testTaskProgressAggregator, times(1)).aggregate(TASK_ID);
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
        assertThat(firstSnapshot.getStatus()).isEqualTo(ExecutionTaskStatus.PASSED.getCode());
        assertThat(secondSnapshot.getStatus()).isEqualTo(ExecutionTaskStatus.PASSED.getCode());
    }

    /**
     * 首次受理终态结果后应聚合进度并按剩余额度派发
     */
    @Test
    void shouldAggregateAndDispatchAfterAcceptingTerminalResult() {
        TaskExecution running = executionWithStatus(ExecutionTaskStatus.RUNNING.getCode());
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(running);
        when(taskExecutionRepository.acceptResult(running)).thenReturn(true);
        when(testTaskProgressAggregator.aggregate(TASK_ID)).thenReturn(2);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        verify(testTaskProgressAggregator, times(1)).aggregate(TASK_ID);
        verify(taskExecutionDispatcher, times(1)).dispatchPending(TASK_ID, 2);
    }

    /**
     * 超时回收写入的错误遇到迟到真实结果时应落库、清空超时文案并重新收敛任务，不再安排重试
     */
    @Test
    void shouldAcceptLateResultAndReopenTaskAfterTimeoutRecovery() {
        TaskExecution recovered = executionWithStatus(ExecutionTaskStatus.ERROR.getCode());
        recovered.setErrorMessage(TIMEOUT_RECOVERY_ERROR_MESSAGE);
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(recovered);
        when(taskExecutionRepository.acceptLateResult(recovered)).thenReturn(true);
        when(testTaskProgressAggregator.aggregateAfterLateResult(TASK_ID, 1)).thenReturn(0);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        assertThat(recovered.getStatus()).isEqualTo(ExecutionTaskStatus.PASSED.getCode());
        assertThat(recovered.getErrorMessage()).isNull();
        verify(taskExecutionRepository, times(1)).acceptLateResult(recovered);
        verify(taskExecutionRepository, never()).acceptResult(any());
        verify(testTaskProgressAggregator, times(1)).aggregateAfterLateResult(TASK_ID, 1);
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
        verify(taskExecutionRepository, never()).save(any());
        verify(taskExecutionDispatchPort, never()).reportRetryExhausted(anyLong(), anyLong(), anyInt());
    }

    /**
     * 迟到结果条件更新影响 0 行说明已被其他投递受理，不得重复收敛
     */
    @Test
    void shouldSkipLateAggregationWhenLateConditionalUpdateFails() {
        TaskExecution recovered = executionWithStatus(ExecutionTaskStatus.ERROR.getCode());
        recovered.setErrorMessage(TIMEOUT_RECOVERY_ERROR_MESSAGE);
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(recovered);
        when(taskExecutionRepository.acceptLateResult(recovered)).thenReturn(false);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        verify(taskExecutionRepository, times(1)).acceptLateResult(recovered);
        verify(testTaskProgressAggregator, never()).aggregateAfterLateResult(anyLong(), anyInt());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 读取快照后记录被扫描器回收时，应改用迟到受理条件落库，不能当作重复投递丢弃
     */
    @Test
    void shouldFallbackToLateAcceptWhenRecoveredBetweenReadAndUpdate() {
        TaskExecution runningSnapshot = executionWithStatus(ExecutionTaskStatus.RUNNING.getCode());
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(runningSnapshot);
        when(taskExecutionRepository.acceptResult(runningSnapshot)).thenReturn(false);
        when(taskExecutionRepository.acceptLateResult(runningSnapshot)).thenReturn(true);
        when(testTaskProgressAggregator.aggregateAfterLateResult(TASK_ID, 1)).thenReturn(0);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        assertThat(runningSnapshot.getStatus()).isEqualTo(ExecutionTaskStatus.PASSED.getCode());
        verify(taskExecutionRepository, times(1)).acceptLateResult(runningSnapshot);
        verify(testTaskProgressAggregator, times(1)).aggregateAfterLateResult(TASK_ID, 1);
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionRepository, never()).save(any());
        verify(taskExecutionDispatchPort, never()).reportRetryExhausted(anyLong(), anyLong(), anyInt());
    }

    /**
     * 任务取消后节点迟到的通过结果应被忽略，避免出现「任务已取消、执行通过」
     */
    @Test
    void shouldIgnorePassedResultWhenExecutionCancelled() {
        TaskExecution cancelled = executionWithStatus(ExecutionTaskStatus.CANCELLED.getCode());
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(cancelled);

        handler.accept(result(ExecutionTaskStatus.PASSED, null));

        assertThat(cancelled.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
        verify(taskExecutionRepository, never()).acceptResult(any());
        verify(taskExecutionRepository, never()).acceptLateResult(any());
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 超长回传字段应按列宽截断后再落库，避免数据超长导致整条结果进入死信
     */
    @Test
    void shouldTruncateOversizedResultFieldsBeforePersisting() {
        TaskExecution running = executionWithStatus(ExecutionTaskStatus.RUNNING.getCode());
        when(taskExecutionRepository.findById(EXECUTION_ID)).thenReturn(running);
        when(taskExecutionRepository.existsStepResult(EXECUTION_ID)).thenReturn(false);
        when(taskExecutionRepository.acceptResult(running)).thenReturn(true);
        when(testTaskProgressAggregator.aggregate(TASK_ID)).thenReturn(0);
        String longAction = "a".repeat(40);
        String longAssert = "b".repeat(40);
        String longActual = "c".repeat(700);
        String longError = "d".repeat(700);
        String longLocator = "e".repeat(700);
        ExecutionStepData step = new ExecutionStepData(1, longAction, longAssert, 0,
                longActual, 100L, longError, longLocator);
        ExecutionResultData result = new ExecutionResultData(
                EXECUTION_ID, ExecutionTaskStatus.FAILED.getCode(), null, null, 1000L,
                1, "执行失败", "s".repeat(700), "v".repeat(700), List.of(step));

        handler.accept(result);

        assertThat(running.getScreenshotUrl()).hasSize(512);
        assertThat(running.getVideoUrl()).hasSize(512);
        assertThat(running.getStepResults()).hasSize(1);
        var savedStep = running.getStepResults().getFirst();
        assertThat(savedStep.getActionType()).hasSize(32);
        assertThat(savedStep.getAssertType()).hasSize(32);
        assertThat(savedStep.getActualValue()).hasSize(512);
        assertThat(savedStep.getErrorMessage()).hasSize(512);
        assertThat(savedStep.getLocatorUsed()).hasSize(600);
    }

    /**
     * 构造指定状态的任务执行记录
     *
     * @param status 执行状态
     * @return 任务执行记录
     */
    private TaskExecution executionWithStatus(String status) {
        return TaskExecution.builder()
                .id(EXECUTION_ID)
                .taskId(TASK_ID)
                .caseId(10L)
                .attemptNo(1)
                .retryIndex(0)
                .status(status)
                .build();
    }

    /**
     * 构造节点回传的执行结果
     *
     * @param status       执行状态
     * @param errorMessage 错误信息
     * @return 执行结果数据
     */
    private ExecutionResultData result(ExecutionTaskStatus status, String errorMessage) {
        return new ExecutionResultData(
                EXECUTION_ID, status.getCode(), null, null, null,
                null, errorMessage, null, null, null);
    }
}
