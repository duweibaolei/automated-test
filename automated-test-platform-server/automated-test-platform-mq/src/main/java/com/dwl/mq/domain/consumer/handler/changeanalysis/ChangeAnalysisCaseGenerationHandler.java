package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 变更分析完成自动生成用例处理器
 * <p>
 * 消费变更分析完成事件，通过模型层 ChangeCaseGenerationPort 自动生成用例；
 * 本模块只依赖 model 层端口，不引用 service 与 dao；分析结果已在事件发布前落库，
 * 生成失败不影响已落库的分析结论
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Order(20)
@RequiredArgsConstructor
public class ChangeAnalysisCaseGenerationHandler
        implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

    /**
     * 自动生成用例端口
     */
    private final ChangeCaseGenerationPort changeCaseGenerationPort;

    /**
     * 处理变更分析完成事件
     *
     * @param event 变更分析完成事件
     */
    @Override
    public void handle(ChangeAnalysisCompletedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getAnalysisId())) {
            log.warn("变更分析完成事件缺少 analysisId，已跳过用例生成");
            return;
        }
        int created = changeCaseGenerationPort.generateForAnalysis(event.getAnalysisId());
        log.info("变更分析的自动用例生成完成：analysisId={}，created={}",
                event.getAnalysisId(), created);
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
