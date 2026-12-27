package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.auto.ChangeBusinessLinkGenerationPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 变更分析完成自动生成业务链路处理器
 * <p>
 * 消费变更分析完成事件，通过模型层 ChangeBusinessLinkGenerationPort 按影响范围生成业务链路；
 * 生成失败只记录日志并吞掉异常，不影响事件确认与其余处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Order(30)
@RequiredArgsConstructor
public class ChangeAnalysisBusinessLinkHandler
        implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

    /**
     * 业务链路自动生成端口
     */
    private final ChangeBusinessLinkGenerationPort changeBusinessLinkGenerationPort;

    /**
     * 处理变更分析完成事件
     *
     * @param event 变更分析完成事件
     */
    @Override
    public void handle(ChangeAnalysisCompletedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getAnalysisId())) {
            log.warn("变更分析完成事件缺少 analysisId，已跳过业务链路生成");
            return;
        }
        try {
            Long linkId = changeBusinessLinkGenerationPort.generateForAnalysis(event.getAnalysisId());
            log.info("变更分析的自动业务链路生成完成：analysisId={}，linkId={}",
                    event.getAnalysisId(), linkId);
        } catch (RuntimeException exception) {
            log.error("变更分析的自动业务链路生成失败：analysisId={}", event.getAnalysisId(), exception);
        }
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
