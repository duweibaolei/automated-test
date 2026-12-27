package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.auto.ChangeTagGenerationPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

/**
 * 变更分析完成自动生成用例标签处理器测试
 * <p>
 * 覆盖正常调用端口与端口异常时吞掉异常保证事件确认
 *
 * @Author ByDWL
 */
class ChangeAnalysisTagGenerationHandlerTest {

    private final ChangeTagGenerationPort changeTagGenerationPort = mock(ChangeTagGenerationPort.class);

    private final ChangeAnalysisTagGenerationHandler handler =
            new ChangeAnalysisTagGenerationHandler(changeTagGenerationPort);

    @Test
    @DisplayName("按分析 ID 调用标签生成端口")
    void shouldInvokeTagGenerationPort() {
        ChangeAnalysisCompletedEvent event = mock(ChangeAnalysisCompletedEvent.class);
        when(event.getAnalysisId()).thenReturn(7L);
        when(changeTagGenerationPort.generateForAnalysis(7L)).thenReturn(5);

        handler.handle(event);

        verify(changeTagGenerationPort).generateForAnalysis(7L);
        assertThat(handler.eventType()).isEqualTo(ChangeAnalysisCompletedEvent.class);
    }

    @Test
    @DisplayName("打标异常时吞掉异常不影响事件确认")
    void shouldSwallowException() {
        ChangeAnalysisCompletedEvent event = mock(ChangeAnalysisCompletedEvent.class);
        when(event.getAnalysisId()).thenReturn(7L);
        when(changeTagGenerationPort.generateForAnalysis(7L))
                .thenThrow(new IllegalStateException("打标失败"));

        assertThatCode(() -> handler.handle(event)).doesNotThrowAnyException();
    }
}
