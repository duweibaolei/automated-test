package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.auto.ChangeTagGenerationPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 变更分析完成自动生成用例标签处理器
 * <p>
 * 消费变更分析完成事件，通过模型层 ChangeTagGenerationPort 为圈选用例构建并绑定标签；
 * 生成失败只记录日志并吞掉异常，不影响事件确认与其余处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Order(40)
@RequiredArgsConstructor
public class ChangeAnalysisTagGenerationHandler
        implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

    /**
     * 用例标签自动生成端口
     */
    private final ChangeTagGenerationPort changeTagGenerationPort;

    /**
     * 处理变更分析完成事件
     *
     * @param event 变更分析完成事件
     */
    @Override
    public void handle(ChangeAnalysisCompletedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getAnalysisId())) {
            log.warn("变更分析完成事件缺少 analysisId，已跳过自动标签生成");
            return;
        }
        try {
            int bound = changeTagGenerationPort.generateForAnalysis(event.getAnalysisId());
            log.info("变更分析的自动标签生成完成：analysisId={}，bound={}",
                    event.getAnalysisId(), bound);
        } catch (RuntimeException exception) {
            log.error("变更分析的自动标签生成失败：analysisId={}", event.getAnalysisId(), exception);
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
