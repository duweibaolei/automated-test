package com.dwl.service.execution.application.handler.task;

import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.service.execution.application.handler.execution.command.TriggerTestTaskCommandHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.dwl.service.execution.application.handler.task.command.task.CreateTestTaskCommandHandler;
import com.dwl.service.execution.application.handler.task.support.AutoTaskCreationPortImpl;

/**
 * 自动任务创建端口实现测试
 * <p>
 * 覆盖默认环境解析、创建后自动触发、触发失败保留任务以及按分析幂等跳过
 *
 * @Author ByDWL
 */
class AutoTaskCreationPortImplTest {

    private final CreateTestTaskCommandHandler createTestTaskCommandHandler =
            mock(CreateTestTaskCommandHandler.class);
    private final TestTaskRepository testTaskRepository = mock(TestTaskRepository.class);
    private final ExecutionEnvironmentPort executionEnvironmentPort = mock(ExecutionEnvironmentPort.class);
    private final TriggerTestTaskCommandHandler triggerTestTaskCommandHandler =
            mock(TriggerTestTaskCommandHandler.class);

    private final AutoTaskCreationPortImpl port = new AutoTaskCreationPortImpl(
            createTestTaskCommandHandler, testTaskRepository,
            executionEnvironmentPort, triggerTestTaskCommandHandler);

    @BeforeEach
    void setUp() {
        when(testTaskRepository.existsByTriggerSourceAndAnalysisId("auto", 7L)).thenReturn(false);
        when(executionEnvironmentPort.findDefaultEnabledEnvironmentId()).thenReturn(Optional.of(900L));
        when(createTestTaskCommandHandler.handle(any())).thenReturn(55L);
    }

    @Test
    @DisplayName("创建自动任务时写入默认环境并立即触发")
    void shouldResolveDefaultEnvironmentAndTriggerAfterCreate() {
        Long taskId = port.createAutoTask(7L, List.of(101L, 102L));

        assertThat(taskId).isEqualTo(55L);
        ArgumentCaptor<CreateTestTaskCommand> createCaptor =
                ArgumentCaptor.forClass(CreateTestTaskCommand.class);
        verify(createTestTaskCommandHandler).handle(createCaptor.capture());
        assertThat(createCaptor.getValue().getEnvId()).isEqualTo(900L);
        assertThat(createCaptor.getValue().getAnalysisId()).isEqualTo(7L);
        assertThat(createCaptor.getValue().getCaseIds()).containsExactly(101L, 102L);
        ArgumentCaptor<TriggerTestTaskCommand> triggerCaptor =
                ArgumentCaptor.forClass(TriggerTestTaskCommand.class);
        verify(triggerTestTaskCommandHandler).handle(triggerCaptor.capture());
        assertThat(triggerCaptor.getValue().getTaskId()).isEqualTo(55L);
    }

    @Test
    @DisplayName("触发失败时保留已创建任务且不抛出异常")
    void shouldKeepCreatedTaskWhenTriggerFails() {
        doThrow(new IllegalStateException("没有可用执行节点"))
                .when(triggerTestTaskCommandHandler).handle(any());

        Long taskId = port.createAutoTask(7L, List.of(101L));

        assertThat(taskId).isEqualTo(55L);
        verify(triggerTestTaskCommandHandler).handle(any());
    }

    @Test
    @DisplayName("已存在自动任务时跳过创建与触发")
    void shouldSkipWhenAutoTaskAlreadyExists() {
        when(testTaskRepository.existsByTriggerSourceAndAnalysisId("auto", 7L)).thenReturn(true);

        Long taskId = port.createAutoTask(7L, List.of(101L));

        assertThat(taskId).isNull();
        verify(createTestTaskCommandHandler, never()).handle(any());
        verify(triggerTestTaskCommandHandler, never()).handle(any());
    }

    @Test
    @DisplayName("没有圈选用例时跳过创建")
    void shouldSkipWhenCaseIdsEmpty() {
        Long taskId = port.createAutoTask(7L, List.of());

        assertThat(taskId).isNull();
        verifyNoInteractions(createTestTaskCommandHandler, triggerTestTaskCommandHandler);
    }
}
