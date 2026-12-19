package com.dwl.service.execution.application.service.task;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.event.TaskCompletedEvent;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 任务进度聚合迟到结果恢复测试
 * <p>
 * 覆盖终态任务在迟到真实结果后重新打开并按真实执行记录重新收敛，普通聚合仍跳过终态任务
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class TestTaskProgressAggregatorTest {

    private static final Long TASK_ID = 1L;

    @Mock
    private TaskExecutionRepository taskExecutionRepository;

    @Mock
    private TestTaskRepository testTaskRepository;

    @Mock
    private DomainEventPublisher domainEventPublisher;

    @InjectMocks
    private TestTaskProgressAggregator aggregator;

    /**
     * 迟到结果到达后应重新打开失败任务，并按全部通过的记录收敛为完成
     */
    @Test
    void shouldReopenFailedTaskAndCompleteAfterLateResult() {
        TestTask task = task(ExecutionTaskStatus.FAILED.getCode());
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, 1))
                .thenReturn(List.of(execution(10L, ExecutionTaskStatus.PASSED.getCode()),
                        execution(11L, ExecutionTaskStatus.PASSED.getCode())));

        int remaining = aggregator.aggregateAfterLateResult(TASK_ID, 1);

        assertThat(remaining).isZero();
        assertThat(task.getStatus()).isEqualTo(ExecutionTaskStatus.COMPLETED.getCode());
        assertThat(task.getProgress()).isEqualTo(100);
        assertThat(task.getPassCount()).isEqualTo(2);
        verify(testTaskRepository, times(1)).save(task);
        verify(domainEventPublisher, times(1)).publish(any(TaskCompletedEvent.class));
    }

    /**
     * 普通聚合不得重新打开终态任务，避免普通结果重复收敛
     */
    @Test
    void shouldSkipTerminalTaskOnNormalAggregate() {
        TestTask task = task(ExecutionTaskStatus.FAILED.getCode());
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);

        int remaining = aggregator.aggregate(TASK_ID);

        assertThat(remaining).isZero();
        assertThat(task.getStatus()).isEqualTo(ExecutionTaskStatus.FAILED.getCode());
        verify(taskExecutionRepository, never()).findByTaskIdAndAttemptNo(anyLong(), anyInt());
        verify(testTaskRepository, never()).save(any());
        verify(domainEventPublisher, never()).publish(any());
    }

    /**
     * 已取消任务不属于超时回收终态，迟到结果不得重新打开
     */
    @Test
    void shouldNotReopenCancelledTask() {
        TestTask task = task(ExecutionTaskStatus.CANCELLED.getCode());
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);

        int remaining = aggregator.aggregateAfterLateResult(TASK_ID, 1);

        assertThat(remaining).isZero();
        assertThat(task.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
        verify(testTaskRepository, never()).save(any());
        verify(domainEventPublisher, never()).publish(any());
    }

    /**
     * 历史执行次数的迟到结果不得重新打开当前轮次的终态任务
     */
    @Test
    void shouldNotReopenWhenLateResultBelongsToPreviousAttempt() {
        TestTask task = TestTask.builder()
                .id(TASK_ID).taskNo("TK-0001").taskName("登录回归")
                .status(ExecutionTaskStatus.COMPLETED.getCode())
                .attemptNo(2).concurrency(1).progress(100).build();
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);

        int remaining = aggregator.aggregateAfterLateResult(TASK_ID, 1);

        assertThat(remaining).isZero();
        assertThat(task.getStatus()).isEqualTo(ExecutionTaskStatus.COMPLETED.getCode());
        verify(testTaskRepository, never()).save(any());
        verify(domainEventPublisher, never()).publish(any());
    }

    /**
     * 构造指定状态的测试任务
     *
     * @param status 任务状态
     * @return 测试任务
     */
    private TestTask task(String status) {
        return TestTask.builder()
                .id(TASK_ID)
                .taskNo("TK-0001")
                .taskName("登录回归")
                .status(status)
                .attemptNo(1)
                .concurrency(1)
                .progress(100)
                .build();
    }

    /**
     * 构造指定状态的执行记录
     *
     * @param caseId 用例 ID
     * @param status 执行状态
     * @return 执行记录
     */
    private TaskExecution execution(Long caseId, String status) {
        return TaskExecution.builder()
                .id(100L + caseId)
                .taskId(TASK_ID)
                .caseId(caseId)
                .attemptNo(1)
                .retryIndex(0)
                .status(status)
                .build();
    }
}
