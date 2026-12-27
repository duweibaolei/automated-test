package com.dwl.mq.domain.consumer.handler;

import com.dwl.model.domain.execution.event.TaskCompletedEvent;
import com.dwl.model.domain.quality.port.TaskCompletionSnapshot;
import com.dwl.model.domain.quality.port.TaskReportGenerationPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 任务完成自动生成报告处理器
 * <p>
 * 消费任务完成事件，将事件映射为质量报表域的任务完成快照后，通过模型层
 * TaskReportGenerationPort 生成报告；本模块只依赖 model 层端口，不引用 service 与 dao
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskReportGenerationHandler
        implements DomainEventDispatcher.DomainEventHandler<TaskCompletedEvent> {

    /**
     * 协作依赖：{@link TaskReportGenerationPort}
     */
    private final TaskReportGenerationPort taskReportGenerationPort;

    /**
     * 处理任务完成事件
     *
     * @param event 任务完成事件
     */
    @Override
    public void handle(TaskCompletedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getTaskId())) {
            log.warn("任务完成事件缺少 taskId，已跳过报告生成");
            return;
        }
        TaskCompletionSnapshot snapshot = new TaskCompletionSnapshot(
                event.getTaskId(), event.getTaskNo(), event.getTaskName(), event.getStatus(),
                event.getTotalCount(), event.getPassCount(), event.getFailCount(),
                event.getSkipCount(), event.getStartTime(), event.getEndTime(),
                event.getDurationMs(), event.getAttemptNo());
        Long reportId = taskReportGenerationPort.generate(snapshot);
        log.info("自动报告生成完成：taskId={}，reportId={}",
                event.getTaskId(), reportId);
    }

    /**
     * 声明处理的事件类型
     *
     * @return 任务完成事件类型
     */
    @Override
    public Class<TaskCompletedEvent> eventType() {
        return TaskCompletedEvent.class;
    }
}
