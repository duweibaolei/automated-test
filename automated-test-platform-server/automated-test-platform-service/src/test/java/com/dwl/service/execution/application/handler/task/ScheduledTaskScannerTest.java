package com.dwl.service.execution.application.handler.task;

import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.handler.execution.command.TriggerTestTaskCommandHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import com.dwl.service.execution.application.handler.task.command.task.CreateTestTaskCommandHandler;
import com.dwl.service.execution.application.handler.task.scanner.ScheduledTaskScanner;

/**
 * 定时任务触发失败补偿测试
 * <p>
 * 覆盖抢占后触发失败回退触发时间、已创建实例下一轮复用重试，以及抢占失败不触发
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class ScheduledTaskScannerTest {

    private static final Long TEMPLATE_ID = 1L;
    private static final Long INSTANCE_ID = 99L;
    private static final String CRON = "0 */5 * * * *";

    @Mock
    private TestTaskRepository testTaskRepository;

    @Mock
    private CreateTestTaskCommandHandler createTestTaskCommandHandler;

    @Mock
    private TriggerTestTaskCommandHandler triggerTestTaskCommandHandler;

    /**
     * 抢占后创建实例成功但触发失败时，下一轮应补触发同一实例且不重复创建
     */
    @Test
    void shouldRetrySameInstanceNextScanWhenTriggerFails() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        LocalDateTime previous = now.minusMinutes(5);
        LocalDateTime following = CronExpression.parse(CRON).next(now);
        TestTask template = template(previous);
        stubClaim(template, previous, following);
        when(testTaskRepository.findWithCaseRelationsById(TEMPLATE_ID))
                .thenReturn(templateWithCases());
        when(createTestTaskCommandHandler.handle(any())).thenReturn(INSTANCE_ID);
        doThrow(new IllegalStateException("无可用执行节点"))
                .doNothing()
                .when(triggerTestTaskCommandHandler).handle(any(TriggerTestTaskCommand.class));

        ScheduledTaskScanner scanner = scanner();
        scanner.scanAt(now);
        scanner.scanAt(now.plusSeconds(30));

        verify(createTestTaskCommandHandler, times(1)).handle(any());
        verify(triggerTestTaskCommandHandler, times(2)).handle(any(TriggerTestTaskCommand.class));
        verify(testTaskRepository, times(1)).claimNextFireTime(TEMPLATE_ID, previous, following);
    }

    /**
     * 未创建实例时回退触发时间，使下一轮扫描重新触发
     */
    @Test
    void shouldReleaseNextFireTimeWhenInstanceNotCreated() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        LocalDateTime previous = now.minusMinutes(5);
        LocalDateTime following = CronExpression.parse(CRON).next(now);
        TestTask template = template(previous);
        stubClaim(template, previous, following);
        when(testTaskRepository.findWithCaseRelationsById(TEMPLATE_ID))
                .thenReturn(templateWithCases());
        when(createTestTaskCommandHandler.handle(any()))
                .thenThrow(new IllegalStateException("任务编号生成冲突"));

        scanner().scanAt(now);

        verify(testTaskRepository).claimNextFireTime(TEMPLATE_ID, following, previous);
        verify(triggerTestTaskCommandHandler, never()).handle(any(TriggerTestTaskCommand.class));
    }

    /**
     * 模板无关联用例属于可恢复失败，应回退触发时间等待下一轮
     */
    @Test
    void shouldReleaseNextFireTimeWhenTemplateHasNoCases() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        LocalDateTime previous = now.minusMinutes(5);
        LocalDateTime following = CronExpression.parse(CRON).next(now);
        TestTask template = template(previous);
        stubClaim(template, previous, following);
        when(testTaskRepository.findWithCaseRelationsById(TEMPLATE_ID))
                .thenReturn(TestTask.builder().id(TEMPLATE_ID).caseRelations(List.of()).build());

        scanner().scanAt(now);

        verify(testTaskRepository).claimNextFireTime(TEMPLATE_ID, following, previous);
        verify(createTestTaskCommandHandler, never()).handle(any());
        verify(triggerTestTaskCommandHandler, never()).handle(any(TriggerTestTaskCommand.class));
    }

    /**
     * 抢占失败说明其他实例已触发，本次不得创建实例
     */
    @Test
    void shouldNotFireWhenClaimFails() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        LocalDateTime previous = now.minusMinutes(5);
        when(testTaskRepository.findScheduledTasks()).thenReturn(List.of(template(previous)));
        when(testTaskRepository.claimNextFireTime(eq(TEMPLATE_ID), eq(previous), any()))
                .thenReturn(false);

        assertThatCode(() -> scanner().scanAt(now)).doesNotThrowAnyException();

        verify(createTestTaskCommandHandler, never()).handle(any());
        verify(triggerTestTaskCommandHandler, never()).handle(any(TriggerTestTaskCommand.class));
        verify(testTaskRepository, times(1)).claimNextFireTime(eq(TEMPLATE_ID), eq(previous), any());
    }

    /**
     * 构造调度器
     *
     * @return 调度器
     */
    private ScheduledTaskScanner scanner() {
        return new ScheduledTaskScanner(testTaskRepository,
                createTestTaskCommandHandler, triggerTestTaskCommandHandler);
    }

    /**
     * 桩扫描与抢占
     *
     * @param template  模板
     * @param previous  抢占前触发时间
     * @param following 抢占后触发时间
     */
    private void stubClaim(TestTask template, LocalDateTime previous, LocalDateTime following) {
        when(testTaskRepository.findScheduledTasks()).thenReturn(List.of(template));
        when(testTaskRepository.claimNextFireTime(TEMPLATE_ID, previous, following)).thenReturn(true);
    }

    /**
     * 构造带用例关联的模板
     *
     * @return 模板
     */
    private TestTask templateWithCases() {
        return TestTask.builder()
                .id(TEMPLATE_ID)
                .taskName("登录回归")
                .caseRelations(List.of(TaskCaseRelation.create(TEMPLATE_ID, 10L)))
                .build();
    }

    /**
     * 构造定时任务模板
     *
     * @param nextFireTime 下次触发时间
     * @return 模板
     */
    private TestTask template(LocalDateTime nextFireTime) {
        return TestTask.builder()
                .id(TEMPLATE_ID)
                .taskName("登录回归")
                .enabled(Boolean.TRUE)
                .scheduleCron(CRON)
                .nextFireTime(nextFireTime)
                .build();
    }
}
