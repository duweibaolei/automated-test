package com.dwl.service.execution.application.service.dispatch;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.context.ExecutableCase;
import com.dwl.model.domain.execution.port.context.ExecutableStep;
import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.model.domain.execution.port.testcase.ExecutableCasePort;
import com.dwl.model.domain.execution.repository.TaskExecutionRepository;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.model.domain.test_management.port.login.TestLoginConfig;
import com.dwl.model.domain.test_management.port.login.TestLoginConfigPort;
import com.dwl.model.domain.test_management.port.login.TestUserAccount;
import com.dwl.service.execution.application.service.node.ExecNodeSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 执行指令派发认领测试
 * <p>
 * 覆盖条件认领成功才投递、已被其他派发方认领时跳过，以及取消/暂停在首次派发提交前生效时
 * 放弃投递，防止补派发与结果驱动派发重复执行同一用例；另覆盖节点选点、用例与环境读取
 * 必须发生在任务行锁之前，以及无节点拒绝、取消收敛不被校验报错打断
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class TaskExecutionDispatcherTest {

    private static final Long TASK_ID = 1L;
    private static final Long EXECUTION_ID = 100L;
    private static final Long CASE_ID = 10L;
    private static final Long ENV_ID = 5L;
    private static final Long NODE_ID = 9L;

    @Mock
    private TestTaskRepository testTaskRepository;

    @Mock
    private TaskExecutionRepository taskExecutionRepository;

    @Mock
    private ExecutableCasePort executableCasePort;

    @Mock
    private ExecutionEnvironmentPort executionEnvironmentPort;

    @Mock
    private TaskExecutionDispatchPort taskExecutionDispatchPort;

    @Mock
    private ExecNodeSelector execNodeSelector;

    @Mock
    private TestLoginConfigPort testLoginConfigPort;

    private TaskExecutionDispatcher dispatcher;
    private TestTask testTask;
    private TaskExecution pendingExecution;

    /**
     * 构造派发器与可派发的任务、执行记录
     */
    @BeforeEach
    void setUp() {
        ExecutionDispatchPlanner planner = new ExecutionDispatchPlanner(taskExecutionRepository,
                executableCasePort, executionEnvironmentPort, execNodeSelector);
        TaskExecutionCommandAssembler commandAssembler = new TaskExecutionCommandAssembler(
                testLoginConfigPort, executableCasePort, executionEnvironmentPort);
        dispatcher = new TaskExecutionDispatcher(testTaskRepository, taskExecutionRepository,
                taskExecutionDispatchPort, planner, commandAssembler);
        lenient().when(testLoginConfigPort.load()).thenReturn(Optional.empty());
        testTask = TestTask.builder()
                .id(TASK_ID).status(ExecutionTaskStatus.RUNNING.getCode())
                .attemptNo(1).concurrency(1).browserType("chromium").envId(ENV_ID)
                .build();
        pendingExecution = TaskExecution.builder()
                .id(EXECUTION_ID).taskId(TASK_ID).caseId(CASE_ID)
                .attemptNo(1).retryIndex(0).status(ExecutionTaskStatus.PENDING.getCode())
                .build();
    }

    /**
     * 条件认领成功后投递一次执行指令
     */
    @Test
    void shouldDispatchOnceWhenClaimSucceeds() {
        stubDispatchContext();
        when(taskExecutionRepository.claimForDispatch(any())).thenReturn(true);

        int dispatched = dispatcher.dispatchPending(testTask, 1);

        assertThat(dispatched).isEqualTo(1);
        ArgumentCaptor<TaskExecutionCommand> commandCaptor =
                ArgumentCaptor.forClass(TaskExecutionCommand.class);
        verify(taskExecutionDispatchPort).dispatch(commandCaptor.capture());
        assertThat(commandCaptor.getValue().loginConfig()).isNull();
        verify(testLoginConfigPort, never()).load();
    }

    /**
     * 用例包含登录步骤时才读取并下发登录配置，避免普通用例携带测试账号
     */
    @Test
    void shouldAttachLoginConfigOnlyWhenCaseContainsLoginStep() {
        TestLoginConfig loginConfig = new TestLoginConfig(
                "/api/login", "POST", "application/json",
                Map.of("username", "{username}", "password", "{password}"),
                "Authorization", "", "data.token", "token",
                new TestUserAccount("test-user", "test-password", null, null));
        ExecutableStep loginStep = new ExecutableStep(1, null, ActionType.LOGIN.getCode(), null, null, null, null, null, null, null, null, null);
        stubDispatchContext(new ExecutableCase(CASE_ID, "CASE-0001", "登录用例", List.of(loginStep)));
        when(testLoginConfigPort.load()).thenReturn(Optional.of(loginConfig));
        when(taskExecutionRepository.claimForDispatch(any())).thenReturn(true);

        int dispatched = dispatcher.dispatchPending(testTask, 1);

        assertThat(dispatched).isEqualTo(1);
        ArgumentCaptor<TaskExecutionCommand> commandCaptor =
                ArgumentCaptor.forClass(TaskExecutionCommand.class);
        verify(taskExecutionDispatchPort).dispatch(commandCaptor.capture());
        assertThat(commandCaptor.getValue().loginConfig()).isSameAs(loginConfig);
        verify(testLoginConfigPort, times(1)).load();
    }

    /**
     * 条件认领失败说明记录已被其他派发方认领，本次不得重复投递
     */
    @Test
    void shouldSkipDispatchWhenClaimFails() {
        stubDispatchContext();
        when(taskExecutionRepository.claimForDispatch(any())).thenReturn(false);

        int dispatched = dispatcher.dispatchPending(testTask, 1);

        assertThat(dispatched).isZero();
        verify(taskExecutionDispatchPort, never()).dispatch(any(TaskExecutionCommand.class));
    }

    /**
     * 任务非运行状态时不派发
     */
    @Test
    void shouldSkipWhenTaskNotRunning() {
        testTask.setStatus(ExecutionTaskStatus.PAUSED.getCode());

        int dispatched = dispatcher.dispatchPending(testTask, 1);

        assertThat(dispatched).isZero();
        verify(taskExecutionDispatchPort, never()).dispatch(any(TaskExecutionCommand.class));
    }

    /**
     * 取消事务先提交且此前未读到执行记录时，派发二次校验应放弃投递并把待派发记录收敛为取消
     */
    @Test
    void shouldNotDispatchWhenTaskCancelledBeforeFirstDispatchCommit() {
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, 1))
                .thenReturn(List.of(pendingExecution));
        TestTask cancelled = TestTask.builder()
                .id(TASK_ID).status(ExecutionTaskStatus.CANCELLED.getCode()).attemptNo(1)
                .build();
        when(testTaskRepository.findByIdForUpdate(TASK_ID)).thenReturn(cancelled);

        int dispatched = dispatcher.dispatchPending(testTask, 1);

        assertThat(dispatched).isZero();
        assertThat(pendingExecution.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
        verify(taskExecutionRepository, never()).claimForDispatch(any());
        verify(taskExecutionDispatchPort, never()).dispatch(any(TaskExecutionCommand.class));
    }

    /**
     * 任务被暂停时只放弃本次投递，待派发记录保持 pending 供恢复后继续派发
     */
    @Test
    void shouldKeepPendingWhenTaskPausedBeforeFirstDispatchCommit() {
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, 1))
                .thenReturn(List.of(pendingExecution));
        TestTask paused = TestTask.builder()
                .id(TASK_ID).status(ExecutionTaskStatus.PAUSED.getCode()).attemptNo(1)
                .build();
        when(testTaskRepository.findByIdForUpdate(TASK_ID)).thenReturn(paused);

        int dispatched = dispatcher.dispatchPending(testTask, 1);

        assertThat(dispatched).isZero();
        assertThat(pendingExecution.getStatus()).isEqualTo(ExecutionTaskStatus.PENDING.getCode());
        verify(taskExecutionRepository, never()).claimForDispatch(any());
        verify(taskExecutionDispatchPort, never()).dispatch(any(TaskExecutionCommand.class));
    }

    /**
     * 节点选点、用例与环境读取必须发生在任务行锁之前，避免锁窗口覆盖跨域 I/O
     */
    @Test
    void shouldLoadDispatchContextBeforeTaskRowLock() {
        stubDispatchContext();
        when(taskExecutionRepository.claimForDispatch(any())).thenReturn(true);

        dispatcher.dispatchPending(testTask, 1);

        InOrder inOrder = inOrder(execNodeSelector, executableCasePort, executionEnvironmentPort,
                testTaskRepository);
        inOrder.verify(execNodeSelector).candidates("chromium");
        inOrder.verify(executableCasePort).findByIds(List.of(CASE_ID));
        inOrder.verify(executionEnvironmentPort).findEnvironment(ENV_ID);
        inOrder.verify(testTaskRepository).findByIdForUpdate(TASK_ID);
    }

    /**
     * 首次派发要求有节点时，无可用节点仍抛 3010 让触发事务回滚
     */
    @Test
    void shouldRejectWhenNoNodeAvailableAndRequired() {
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, 1))
                .thenReturn(List.of(pendingExecution));
        when(execNodeSelector.candidates("chromium")).thenReturn(List.of());
        when(testTaskRepository.findByIdForUpdate(TASK_ID)).thenReturn(testTask);

        assertThatThrownBy(() -> dispatcher.dispatchPending(testTask, 1, true))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).getErrorCode())
                .isEqualTo(ErrorCode.EXEC_NODE_UNAVAILABLE);
        verify(taskExecutionRepository, never()).claimForDispatch(any());
        verify(taskExecutionDispatchPort, never()).dispatch(any(TaskExecutionCommand.class));
    }

    /**
     * 用例在取消提交后已不可读时，取消收敛优先：不因校验报错放弃把待派发记录置为取消
     */
    @Test
    void shouldCancelPendingWhenTaskCancelledEvenIfCaseMissing() {
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, 1))
                .thenReturn(List.of(pendingExecution));
        when(execNodeSelector.candidates("chromium"))
                .thenReturn(List.of(new ExecNodeSelector.Candidate(NODE_ID, "node-a", 2, 0)));
        when(executableCasePort.findByIds(List.of(CASE_ID))).thenReturn(List.of());
        TestTask cancelled = TestTask.builder()
                .id(TASK_ID).status(ExecutionTaskStatus.CANCELLED.getCode()).attemptNo(1)
                .build();
        when(testTaskRepository.findByIdForUpdate(TASK_ID)).thenReturn(cancelled);

        int dispatched = dispatcher.dispatchPending(testTask, 1);

        assertThat(dispatched).isZero();
        assertThat(pendingExecution.getStatus()).isEqualTo(ExecutionTaskStatus.CANCELLED.getCode());
        verify(taskExecutionRepository, never()).claimForDispatch(any());
        verify(taskExecutionDispatchPort, never()).dispatch(any(TaskExecutionCommand.class));
    }

    /**
     * 桩派发所需的任务、节点、用例与环境上下文
     */
    private void stubDispatchContext() {
        stubDispatchContext(new ExecutableCase(CASE_ID, "CASE-0001", "登录用例", List.of()));
    }

    /**
     * 桩派发所需上下文并指定可执行用例
     *
     * @param executableCase 可执行用例
     */
    private void stubDispatchContext(ExecutableCase executableCase) {
        when(testTaskRepository.findByIdForUpdate(TASK_ID)).thenReturn(testTask);
        when(taskExecutionRepository.findByTaskIdAndAttemptNo(TASK_ID, 1))
                .thenReturn(List.of(pendingExecution));
        when(execNodeSelector.candidates("chromium"))
                .thenReturn(List.of(new ExecNodeSelector.Candidate(NODE_ID, "node-a", 2, 0)));
        when(executableCasePort.findByIds(List.of(CASE_ID)))
                .thenReturn(List.of(executableCase));
        when(executionEnvironmentPort.findCaseContexts(List.of(CASE_ID))).thenReturn(Map.of());
        when(executionEnvironmentPort.findEnvironment(ENV_ID))
                .thenReturn(Optional.of(new EnvironmentContext(ENV_ID, "dev", "开发环境",
                        "http://localhost", 1, Map.of(), List.of())));
        when(taskExecutionRepository.countRunningByNodeIds(List.of(NODE_ID))).thenReturn(Map.of());
    }
}
