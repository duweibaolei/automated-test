package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.model.domain.execution.repository.ExecNodeRepository;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.task.CancelTestTaskCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.dwl.service.execution.application.handler.task.command.task.CancelTestTaskCommandHandler;

/**
 * 取消测试任务命令处理器测试
 * <p>
 * 覆盖取消时同步取消执行记录并向正在执行的节点投递取消指令，防止任务已取消但执行记录仍回传通过
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class CancelTestTaskCommandHandlerTest {

    private static final Long TASK_ID = 1L;
    private static final Long EXECUTION_ID = 100L;
    private static final Long NODE_ID = 9L;
    private static final String NODE_NAME = "node-01";

    @Mock
    private TestTaskRepository testTaskRepository;

    @Mock
    private TaskExecutionRepository taskExecutionRepository;

    @Mock
    private ExecNodeRepository execNodeRepository;

    @Mock
    private TaskExecutionDispatchPort taskExecutionDispatchPort;

    @InjectMocks
    private CancelTestTaskCommandHandler handler;

    /**
     * 取消运行中任务时，正在执行的记录置为取消并向所属节点投递取消指令
     */
    @Test
    void shouldCancelRunningExecutionAndNotifyNode() {
        TestTask task = task(ExecutionTaskStatus.RUNNING);
        TaskExecution execution = execution(ExecutionTaskStatus.RUNNING, NODE_ID);
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);
        when(testTaskRepository.updateStatusIfCurrent(task, TestTask.cancellableStatuses())).thenReturn(true);
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, task.getAttemptNo()))
                .thenReturn(List.of(execution));
        when(taskExecutionRepository.cancelIfActive(execution)).thenReturn(true);
        when(execNodeRepository.findById(NODE_ID))
                .thenReturn(ExecNode.builder().id(NODE_ID).nodeName(NODE_NAME).build());

        handler.handle(new CancelTestTaskCommand(TASK_ID));

        assertThat(task.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
        assertThat(execution.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
        verify(taskExecutionDispatchPort).cancel(TASK_ID, EXECUTION_ID, NODE_NAME, "任务已取消");
    }

    /**
     * 待执行的记录只置为取消，不投递取消指令
     */
    @Test
    void shouldNotNotifyNodeForPendingExecution() {
        TestTask task = task(ExecutionTaskStatus.RUNNING);
        TaskExecution execution = execution(ExecutionTaskStatus.PENDING, NODE_ID);
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);
        when(testTaskRepository.updateStatusIfCurrent(task, TestTask.cancellableStatuses())).thenReturn(true);
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, task.getAttemptNo()))
                .thenReturn(List.of(execution));
        when(taskExecutionRepository.cancelIfActive(execution)).thenReturn(true);

        handler.handle(new CancelTestTaskCommand(TASK_ID));

        assertThat(execution.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
        verify(taskExecutionDispatchPort, never()).cancel(any(), any(), any(), any());
    }

    /**
     * 已进入终态的记录不参与取消，避免覆盖节点已回传的结果
     */
    @Test
    void shouldSkipTerminalExecution() {
        TestTask task = task(ExecutionTaskStatus.RUNNING);
        TaskExecution execution = execution(ExecutionTaskStatus.PASSED, NODE_ID);
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);
        when(testTaskRepository.updateStatusIfCurrent(task, TestTask.cancellableStatuses())).thenReturn(true);
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, task.getAttemptNo()))
                .thenReturn(List.of(execution));

        handler.handle(new CancelTestTaskCommand(TASK_ID));

        assertThat(execution.getStatus()).isEqualTo(ExecutionTaskStatus.PASSED.getCode());
        verify(taskExecutionRepository, never()).cancelIfActive(any());
        verify(taskExecutionDispatchPort, never()).cancel(any(), any(), any(), any());
    }

    /**
     * 条件更新未命中说明结果已受理，此时不能再向节点投递取消指令
     */
    @Test
    void shouldNotNotifyNodeWhenConditionalCancelMissed() {
        TestTask task = task(ExecutionTaskStatus.RUNNING);
        TaskExecution execution = execution(ExecutionTaskStatus.RUNNING, NODE_ID);
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);
        when(testTaskRepository.updateStatusIfCurrent(task, TestTask.cancellableStatuses())).thenReturn(true);
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, task.getAttemptNo()))
                .thenReturn(List.of(execution));
        when(taskExecutionRepository.cancelIfActive(execution)).thenReturn(false);

        handler.handle(new CancelTestTaskCommand(TASK_ID));

        verify(taskExecutionDispatchPort, never()).cancel(any(), any(), any(), any());
    }

    /**
     * 节点记录缺失时只告警，取消本身仍然成功，避免取消事务整体回滚
     */
    @Test
    void shouldNotNotifyNodeWhenNodeMissing() {
        TestTask task = task(ExecutionTaskStatus.RUNNING);
        TaskExecution execution = execution(ExecutionTaskStatus.RUNNING, NODE_ID);
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);
        when(testTaskRepository.updateStatusIfCurrent(task, TestTask.cancellableStatuses())).thenReturn(true);
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, task.getAttemptNo()))
                .thenReturn(List.of(execution));
        when(taskExecutionRepository.cancelIfActive(execution)).thenReturn(true);
        when(execNodeRepository.findById(NODE_ID)).thenReturn(null);

        handler.handle(new CancelTestTaskCommand(TASK_ID));

        verify(taskExecutionDispatchPort, never()).cancel(any(), any(), any(), any());
        assertThat(task.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
    }

    /**
     * 任务状态已被其他请求推进时直接报错，不再取消执行记录
     */
    @Test
    void shouldRejectWhenTaskStatusChanged() {
        TestTask task = task(ExecutionTaskStatus.RUNNING);
        when(testTaskRepository.findById(TASK_ID)).thenReturn(task);
        when(testTaskRepository.updateStatusIfCurrent(task, TestTask.cancellableStatuses())).thenReturn(false);

        assertThatThrownBy(() -> handler.handle(new CancelTestTaskCommand(TASK_ID)))
                .isInstanceOf(BusinessException.class);
        verify(taskExecutionRepository, never()).findByTaskIdAndAttemptNo(any(), any());
    }

    /**
     * 构造运行中任务
     *
     * @param status 任务状态
     * @return 测试任务
     */
    private TestTask task(ExecutionTaskStatus status) {
        return TestTask.builder()
                .id(TASK_ID)
                .taskNo("TK-0001")
                .status(status.getCode())
                .attemptNo(1)
                .build();
    }

    /**
     * 构造执行记录
     *
     * @param status 执行状态
     * @param nodeId 节点 ID
     * @return 执行记录
     */
    private TaskExecution execution(ExecutionTaskStatus status, Long nodeId) {
        return TaskExecution.builder()
                .id(EXECUTION_ID)
                .taskId(TASK_ID)
                .nodeId(nodeId)
                .status(status.getCode())
                .attemptNo(1)
                .build();
    }
}
