package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 变更分析完成用例圈选处理器
 * <p>
 * 消费变更分析完成事件，通过代码分析域的 AffectedCaseSelectionPort 圈选受影响用例并落关联；
 * 自动生成用例、业务链路、标签与自动任务均由后续处理器按顺序完成；
 * 处理异常向上抛出，由分发器 basicNack 处理，不影响已落库的分析结果
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Order(10)
@RequiredArgsConstructor
public class ChangeAnalysisCaseSelectionHandler
        implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

    /**
     * 受影响用例圈选端口
     */
    private final AffectedCaseSelectionPort affectedCaseSelectionPort;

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
        log.info("用例圈选完成：analysisId={}，inserted={}", event.getAnalysisId(), inserted);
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
