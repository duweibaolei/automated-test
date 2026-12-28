package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfoPort;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.common.transaction.NoCollisionRetry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.NUMBER_CONFLICT_MAX_ATTEMPTS;
import static org.mockito.Mockito.*;
import com.dwl.service.execution.application.handler.task.command.task.CreateTestTaskCommandHandler;

/**
 * 创建测试任务命令处理器测试
 * <p>
 * 覆盖 TD-208：编号冲突在事务之外重试，冲突耗尽时返回冲突错误码并保留原提示文案；
 * 独立事务执行器在本测试中直通执行，事务边界由独立事务执行器测试验证
 *
 * @Author ByDWL
 */
class CreateTestTaskCommandHandlerTest {

    private static final String TASK_NO = "TASK-20261218-0001";

    private final TestTaskRepository testTaskRepository = mock(TestTaskRepository.class);

    private final TestCaseInfoPort testCaseInfoPort = mock(TestCaseInfoPort.class);

    private final IndependentTransactionExecutor independentTransactionExecutor =
            mock(IndependentTransactionExecutor.class);

    private final CreateTestTaskCommandHandler handler = new CreateTestTaskCommandHandler(
            testTaskRepository, testCaseInfoPort, new NoCollisionRetry(),
            independentTransactionExecutor);

    @BeforeEach
    void setUp() {
        when(independentTransactionExecutor.execute(any()))
                .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(0)).get());
        when(testCaseInfoPort.findByIds(any()))
                .thenReturn(List.of(new TestCaseInfo(1L, "CASE-0001", "用例一", "draft", "manual")));
        when(testTaskRepository.nextTaskNo()).thenReturn(TASK_NO);
    }

    @Test
    @DisplayName("编号冲突后重新取号，第三次成功保存")
    void shouldRetryUntilSaved() {
        doThrow(new DuplicateKeyException("uk_task_no"))
                .doThrow(new DuplicateKeyException("uk_task_no"))
                .doAnswer(invocation -> invocation.getArgument(0))
                .when(testTaskRepository).save(any(TestTask.class));

        Long taskId = handler.handle(command());

        verify(testTaskRepository, times(3)).nextTaskNo();
        verify(testTaskRepository, times(3)).save(any(TestTask.class));
        assertThat(taskId).isNull();
    }

    @Test
    @DisplayName("连续冲突达到最大尝试次数后返回冲突错误码与原提示文案")
    void shouldFailWithConflictCodeAfterMaxAttempts() {
        doThrow(new DuplicateKeyException("uk_task_no"))
                .when(testTaskRepository).save(any(TestTask.class));

        assertThatThrownBy(() -> handler.handle(command()))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> {
                    BusinessException businessException = (BusinessException) exception;
                    assertThat(businessException.getCode()).isEqualTo(ErrorCode.CONFLICT.getCode());
                    assertThat(businessException.getMessage()).isEqualTo("任务编号生成冲突，请重试");
                });
        verify(testTaskRepository, times(NUMBER_CONFLICT_MAX_ATTEMPTS)).save(any(TestTask.class));
    }

    @Test
    @DisplayName("用例为空时不进入事务也不取号")
    void shouldRejectEmptyCases() {
        CreateTestTaskCommand command = command();
        command.setCaseIds(List.of());

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).getCode())
                .isEqualTo(ErrorCode.TASK_CASE_EMPTY.getCode());
        verify(testTaskRepository, never()).nextTaskNo();
        verify(independentTransactionExecutor, never()).execute(any());
    }

    /**
     * 构造创建命令
     *
     * @return 创建测试任务命令
     */
    private CreateTestTaskCommand command() {
        return CreateTestTaskCommand.builder()
                .taskName("回归任务")
                .triggerSource(SourceType.AUTO.getCode())
                .caseIds(List.of(1L))
                .build();
    }
}
