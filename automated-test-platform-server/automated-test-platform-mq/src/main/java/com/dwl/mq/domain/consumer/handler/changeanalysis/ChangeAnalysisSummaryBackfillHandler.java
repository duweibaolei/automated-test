package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.ChangeAnalysisSummaryPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 变更分析完成摘要补齐处理器
 * <p>
 * 消费变更分析完成事件，通过模型层 ChangeAnalysisSummaryPort 异步补齐 AI 摘要；
 * 分析结果已在事件发布前落库，AI 失败只记录降级原因，不影响已落库结论；
 * 本模块只依赖 model 层端口，不引用 service 与 dao
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Order(60)
@RequiredArgsConstructor
public class ChangeAnalysisSummaryBackfillHandler
        implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

    /**
     * 分析摘要生成端口
     */
    private final ChangeAnalysisSummaryPort changeAnalysisSummaryPort;

    /**
     * 处理变更分析完成事件
     *
     * @param event 变更分析完成事件
     */
    @Override
    public void handle(ChangeAnalysisCompletedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getAnalysisId())) {
            log.warn("变更分析完成事件缺少 analysisId，已跳过 AI 摘要生成");
            return;
        }
        changeAnalysisSummaryPort.generateSummary(event.getAnalysisId());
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
