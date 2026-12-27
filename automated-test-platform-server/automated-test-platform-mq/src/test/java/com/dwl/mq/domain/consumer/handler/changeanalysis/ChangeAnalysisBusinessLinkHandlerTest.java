package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.auto.ChangeBusinessLinkGenerationPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

/**
 * 变更分析完成自动生成业务链路处理器测试
 * <p>
 * 覆盖正常调用端口与端口异常时吞掉异常保证事件确认
 *
 * @Author ByDWL
 */
class ChangeAnalysisBusinessLinkHandlerTest {

    private final ChangeBusinessLinkGenerationPort changeBusinessLinkGenerationPort =
            mock(ChangeBusinessLinkGenerationPort.class);

    private final ChangeAnalysisBusinessLinkHandler handler =
            new ChangeAnalysisBusinessLinkHandler(changeBusinessLinkGenerationPort);

    @Test
    @DisplayName("按分析 ID 调用业务链路生成端口")
    void shouldInvokeGenerationPort() {
        ChangeAnalysisCompletedEvent event = mock(ChangeAnalysisCompletedEvent.class);
        when(event.getAnalysisId()).thenReturn(7L);
        when(changeBusinessLinkGenerationPort.generateForAnalysis(7L)).thenReturn(88L);

        handler.handle(event);

        verify(changeBusinessLinkGenerationPort).generateForAnalysis(7L);
        assertThat(handler.eventType()).isEqualTo(ChangeAnalysisCompletedEvent.class);
    }

    @Test
    @DisplayName("生成异常时吞掉异常不影响事件确认")
    void shouldSwallowException() {
        ChangeAnalysisCompletedEvent event = mock(ChangeAnalysisCompletedEvent.class);
        when(event.getAnalysisId()).thenReturn(7L);
        when(changeBusinessLinkGenerationPort.generateForAnalysis(7L))
                .thenThrow(new IllegalStateException("生成失败"));

        assertThatCode(() -> handler.handle(event)).doesNotThrowAnyException();
    }
}
