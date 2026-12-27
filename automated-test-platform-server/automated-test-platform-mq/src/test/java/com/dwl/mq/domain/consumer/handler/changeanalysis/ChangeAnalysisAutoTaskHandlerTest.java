package com.dwl.mq.domain.consumer.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.execution.port.task.AutoTaskCreationPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * 变更分析完成自动创建任务处理器测试
 * <p>
 * 覆盖按圈选用例创建自动任务与缺少分析 ID 时跳过
 *
 * @Author ByDWL
 */
class ChangeAnalysisAutoTaskHandlerTest {

    private final AffectedCaseSelectionPort affectedCaseSelectionPort = mock(AffectedCaseSelectionPort.class);
    private final AutoTaskCreationPort autoTaskCreationPort = mock(AutoTaskCreationPort.class);

    private final ChangeAnalysisAutoTaskHandler handler =
            new ChangeAnalysisAutoTaskHandler(affectedCaseSelectionPort, autoTaskCreationPort);

    @Test
    @DisplayName("按圈选用例创建自动任务")
    void shouldCreateAutoTaskBySelectedCases() {
        ChangeAnalysisCompletedEvent event = mock(ChangeAnalysisCompletedEvent.class);
        when(event.getAnalysisId()).thenReturn(7L);
        when(affectedCaseSelectionPort.findSelectedCaseIds(7L)).thenReturn(List.of(101L, 102L));
        when(autoTaskCreationPort.createAutoTask(7L, List.of(101L, 102L))).thenReturn(55L);

        handler.handle(event);

        verify(autoTaskCreationPort).createAutoTask(7L, List.of(101L, 102L));
        assertThat(handler.eventType()).isEqualTo(ChangeAnalysisCompletedEvent.class);
    }

    @Test
    @DisplayName("缺少分析 ID 时跳过创建")
    void shouldSkipWhenAnalysisIdMissing() {
        ChangeAnalysisCompletedEvent event = mock(ChangeAnalysisCompletedEvent.class);
        when(event.getAnalysisId()).thenReturn(null);

        handler.handle(event);

        verifyNoInteractions(affectedCaseSelectionPort, autoTaskCreationPort);
    }
}
