package com.dwl.service.execution.application.handler.execution.recovery;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.service.execution.application.service.dispatch.TaskExecutionDispatcher;
import com.dwl.service.execution.application.service.liveness.ExecutionLivenessEvaluator;
import com.dwl.service.execution.application.service.task.TestTaskProgressAggregator;
import com.dwl.service.execution.config.ExecutionProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 执行记录超时回收测试
 * <p>
 * 覆盖结果消息丢失后 running 记录超时回收、条件更新失败跳过聚合，以及同一任务多记录只收敛一次
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class ExecutionTimeoutRecoveryScannerTest {

    private static final Long TASK_ID = 1L;
    private static final Long EXECUTION_ID = 100L;
    private static final long TIMEOUT_SECONDS = 1800L;
    private static final int BATCH_SIZE = 100;

    @Mock
    private TaskExecutionRepository taskExecutionRepository;

    @Mock
    private TestTaskProgressAggregator testTaskProgressAggregator;

    @Mock
    private TaskExecutionDispatcher taskExecutionDispatcher;

    @Mock
    private ExecutionLivenessEvaluator executionLivenessEvaluator;

    private ExecutionTimeoutRecoveryScanner scanner;

    /**
     * 构造使用固定超时与批量参数被扫描器
     */
    @BeforeEach
    void setUp() {
        ExecutionProperties executionProperties = new ExecutionProperties();
        executionProperties.setRunningTimeoutSeconds(TIMEOUT_SECONDS);
        executionProperties.setRunningRecoveryBatchSize(BATCH_SIZE);
        scanner = new ExecutionTimeoutRecoveryScanner(taskExecutionRepository,
                testTaskProgressAggregator, taskExecutionDispatcher,
                executionLivenessEvaluator, executionProperties);
    }

    /**
     * 超时 running 记录应被回收，并重算任务进度、按剩余额度补派发
     */
    @Test
    void shouldRecoverTimedOutExecutionAndConvergeTask() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        TaskExecution execution = runningExecution(EXECUTION_ID, TASK_ID);
        when(taskExecutionRepository.findTimeoutRunningExecutions(any(), eq(BATCH_SIZE)))
                .thenReturn(List.of(execution));
        when(taskExecutionRepository.recoverTimeoutExecution(
                eq(EXECUTION_ID), any(), eq(now), eq("执行结果超时未回传，已自动回收"))).thenReturn(true);
        when(testTaskProgressAggregator.aggregate(TASK_ID)).thenReturn(2);

        int recovered = scanner.scanAt(now);

        assertThat(recovered).isEqualTo(1);
        verify(taskExecutionRepository).recoverTimeoutExecution(
                eq(EXECUTION_ID), eq(now.minusSeconds(TIMEOUT_SECONDS)), eq(now),
                eq("执行结果超时未回传，已自动回收"));
        verify(testTaskProgressAggregator, times(1)).aggregate(TASK_ID);
        verify(taskExecutionDispatcher, times(1)).dispatchPending(TASK_ID, 2);
    }

    /**
     * 存活判定认为记录仍有运行信号时不得回收，避免长任务被固定阈值误判
     */
    @Test
    void shouldSkipRecoveryWhenExecutionStillAlive() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        when(taskExecutionRepository.findTimeoutRunningExecutions(any(), eq(BATCH_SIZE)))
                .thenReturn(List.of(runningExecution(EXECUTION_ID, TASK_ID)));
        when(executionLivenessEvaluator.isAlive(any(), eq(now))).thenReturn(true);

        int recovered = scanner.scanAt(now);

        assertThat(recovered).isZero();
        verify(taskExecutionRepository, never()).recoverTimeoutExecution(anyLong(), any(), any(), any());
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 条件回收影响 0 行说明记录已被结果受理或其他扫描方回收，应跳过任务聚合与派发
     */
    @Test
    void shouldSkipConvergenceWhenConditionalRecoveryFails() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        when(taskExecutionRepository.findTimeoutRunningExecutions(any(), eq(BATCH_SIZE)))
                .thenReturn(List.of(runningExecution(EXECUTION_ID, TASK_ID)));
        when(taskExecutionRepository.recoverTimeoutExecution(anyLong(), any(), any(), any()))
                .thenReturn(false);

        int recovered = scanner.scanAt(now);

        assertThat(recovered).isZero();
        verify(testTaskProgressAggregator, never()).aggregate(anyLong());
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 同一任务的多条超时记录只聚合一次，避免重复派发与重复收敛
     */
    @Test
    void shouldConvergeEachTaskOnlyOnce() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        when(taskExecutionRepository.findTimeoutRunningExecutions(any(), eq(BATCH_SIZE)))
                .thenReturn(List.of(runningExecution(100L, TASK_ID), runningExecution(101L, TASK_ID)));
        when(taskExecutionRepository.recoverTimeoutExecution(anyLong(), any(), any(), any()))
                .thenReturn(true);
        when(testTaskProgressAggregator.aggregate(TASK_ID)).thenReturn(0);

        int recovered = scanner.scanAt(now);

        assertThat(recovered).isEqualTo(2);
        verify(testTaskProgressAggregator, times(1)).aggregate(TASK_ID);
        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 无剩余并发额度时不触发补派发
     */
    @Test
    void shouldNotDispatchWhenNoRemainingSlots() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        when(taskExecutionRepository.findTimeoutRunningExecutions(any(), eq(BATCH_SIZE)))
                .thenReturn(List.of(runningExecution(EXECUTION_ID, TASK_ID)));
        when(taskExecutionRepository.recoverTimeoutExecution(anyLong(), any(), any(), any()))
                .thenReturn(true);
        when(testTaskProgressAggregator.aggregate(TASK_ID)).thenReturn(0);

        scanner.scanAt(now);

        verify(taskExecutionDispatcher, never()).dispatchPending(anyLong(), anyInt());
    }

    /**
     * 构造 running 状态执行记录
     *
     * @param executionId 执行记录 ID
     * @param taskId      任务 ID
     * @return 执行记录
     */
    private TaskExecution runningExecution(Long executionId, Long taskId) {
        return TaskExecution.builder()
                .id(executionId)
                .taskId(taskId)
                .caseId(10L)
                .attemptNo(1)
                .retryIndex(0)
                .status(ExecutionTaskStatus.RUNNING.getCode())
                .build();
    }
}
