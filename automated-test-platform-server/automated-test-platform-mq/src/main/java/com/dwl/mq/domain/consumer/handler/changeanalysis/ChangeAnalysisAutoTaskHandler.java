package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.execution.port.task.AutoTaskCreationPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 变更分析完成自动创建并触发任务处理器
 * <p>
 * 在所有资产生成处理器之后执行：按圈选结果（含自动生成的用例）创建 auto 来源任务并触发执行；
 * 任务创建与触发由执行域端口负责，触发失败保留 pending 任务
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Order(50)
@RequiredArgsConstructor
public class ChangeAnalysisAutoTaskHandler
        implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

    /**
     * 受影响用例圈选端口
     */
    private final AffectedCaseSelectionPort affectedCaseSelectionPort;

    /**
     * 自动任务创建端口
     */
    private final AutoTaskCreationPort autoTaskCreationPort;

    /**
     * 处理变更分析完成事件
     *
     * @param event 变更分析完成事件
     */
    @Override
    public void handle(ChangeAnalysisCompletedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getAnalysisId())) {
            log.warn("变更分析完成事件缺少 analysisId，已跳过自动任务创建");
            return;
        }
        List<Long> caseIds = affectedCaseSelectionPort.findSelectedCaseIds(event.getAnalysisId());
        Long taskId = autoTaskCreationPort.createAutoTask(event.getAnalysisId(), caseIds);
        log.info("变更分析自动任务处理完成：analysisId={}，cases={}，autoTaskId={}",
                event.getAnalysisId(), Objects.isNull(caseIds) ? 0 : caseIds.size(), taskId);
    }

    /**
     * 声明处理的事件类型
     *
     * @return 变更分析完成事件类型
     */
    @Override
    public Class<ChangeAnalysisCompletedEvent> eventType() {
        return ChangeAnalysisCompletedEvent.class;
    }
}
