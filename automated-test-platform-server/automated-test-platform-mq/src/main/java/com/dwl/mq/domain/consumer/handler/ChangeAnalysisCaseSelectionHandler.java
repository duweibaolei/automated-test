package com.dwl.mq.domain.consumer.handler;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.execution.port.task.AutoTaskCreationPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 变更分析完成用例圈选处理器
 * <p>
 * 消费变更分析完成事件，通过代码分析域的 AffectedCaseSelectionPort 圈选受影响用例，
 * 再经执行域的 AutoTaskCreationPort 按圈选结果创建自动来源任务 (只建任务，不触发执行)；
 * 跨域读写由 dao 侧 ACL 与 service 侧端口实现，本模块只依赖 model 层端口。
 * 处理异常向上抛出，由分发器 basicNack 处理，不影响已落库的分析结果。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeAnalysisCaseSelectionHandler
        implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

    private final AffectedCaseSelectionPort affectedCaseSelectionPort;
    private final AutoTaskCreationPort autoTaskCreationPort;

    /**
     * 处理变更分析完成事件
     *
     * @param event 变更分析完成事件
     */
    @Override
    public void handle(ChangeAnalysisCompletedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getAnalysisId())) {
            log.warn("变更分析完成事件缺少 analysisId，已跳过用例圈选");
            return;
        }
        int inserted = affectedCaseSelectionPort.selectAffectedCases(event.getAnalysisId());
        List<Long> caseIds = affectedCaseSelectionPort.findSelectedCaseIds(event.getAnalysisId());
        Long taskId = autoTaskCreationPort.createAutoTask(event.getAnalysisId(), caseIds);
        log.info("用例圈选完成：analysisId={}，inserted={}，autoTaskId={}",
                event.getAnalysisId(), inserted, taskId);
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
