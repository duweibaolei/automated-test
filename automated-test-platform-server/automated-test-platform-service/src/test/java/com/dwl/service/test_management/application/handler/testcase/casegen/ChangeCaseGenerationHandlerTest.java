package com.dwl.service.test_management.application.handler.testcase.casegen;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationStatePort;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTarget;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTargetQueryPort;
import com.dwl.service.test_management.application.command.testcase.generate.GenerateTestCasesCommand;
import com.dwl.service.test_management.application.handler.testcase.command.generation.ChangeCaseGenerationHandler;
import com.dwl.service.test_management.application.handler.testcase.command.generation.GenerateTestCasesCommandHandler;
import com.dwl.service.test_management.application.port.CaseGenerationAlertPort;
import com.dwl.service.test_management.application.vo.testcase.generation.GeneratedTestCaseVO;
import com.dwl.service.test_management.application.vo.testcase.generation.TestCaseGenerationVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 变更分析自动生成用例处理器测试
 * <p>
 * 覆盖分析级幂等抢占、无目标跳过、多目标生成、部分失败告警、全部失败告警与异常中断等分支
 *
 * @Author ByDWL
 */
class ChangeCaseGenerationHandlerTest {

    private final ChangeCaseTargetQueryPort targetQueryPort = mock(ChangeCaseTargetQueryPort.class);
    private final ChangeCaseGenerationStatePort statePort = mock(ChangeCaseGenerationStatePort.class);
    private final GenerateTestCasesCommandHandler generateHandler = mock(GenerateTestCasesCommandHandler.class);
    private final CaseGenerationAlertPort alertPort = mock(CaseGenerationAlertPort.class);
    private final AffectedCaseSelectionPort affectedCaseSelectionPort = mock(AffectedCaseSelectionPort.class);

    private final ChangeCaseGenerationHandler handler = new ChangeCaseGenerationHandler(
            targetQueryPort, statePort, generateHandler, alertPort, affectedCaseSelectionPort);

    @BeforeEach
    void setUp() {
        when(statePort.claim(any())).thenReturn(true);
    }

    /**
     * 缺少分析 ID 时直接跳过
     */
    @Test
    @DisplayName("缺少分析 ID 时跳过生成")
    void shouldSkipWhenAnalysisIdMissing() {
        int created = handler.generateForAnalysis(null);

        assertThat(created).isZero();
        verifyNoInteractions(targetQueryPort, statePort, generateHandler, alertPort, affectedCaseSelectionPort);
    }

    /**
     * 已被其他消费者抢占时直接跳过，不触发目标解析与告警
     */
    @Test
    @DisplayName("抢占失败时跳过生成")
    void shouldSkipWhenClaimFails() {
        when(statePort.claim(7L)).thenReturn(false);

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isZero();
        verify(statePort).claim(7L);
        verifyNoInteractions(targetQueryPort, generateHandler, alertPort, affectedCaseSelectionPort);
        verify(statePort, never()).markGenerated(any(), any());
    }

    /**
     * 没有页面目标时标记 skipped
     */
    @Test
    @DisplayName("没有页面目标时标记 skipped")
    void shouldMarkSkippedWhenNoTargets() {
        when(targetQueryPort.resolveTargets(7L)).thenReturn(List.of());

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isZero();
        verify(statePort).markSkipped(7L);
        verifyNoInteractions(generateHandler, alertPort);
        verify(statePort, never()).markGenerated(any(), any());
    }

    /**
     * 全部页面生成成功时标记 generated 并累计用例数
     */
    @Test
    @DisplayName("全部页面生成成功时累计创建数量")
    void shouldGenerateAllTargetsSuccessfully() {
        when(targetQueryPort.resolveTargets(7L)).thenReturn(List.of(
                target("/home/report", "报工管理"),
                target("/home/task", "我的任务")));
        TestCaseGenerationVO firstResult = resultWithCount(2);
        TestCaseGenerationVO secondResult = resultWithCount(1);
        when(generateHandler.generateAndPersist(any()))
                .thenReturn(firstResult)
                .thenReturn(secondResult);

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isEqualTo(3);
        ArgumentCaptor<GenerateTestCasesCommand> captor =
                ArgumentCaptor.forClass(GenerateTestCasesCommand.class);
        verify(generateHandler, times(2)).generateAndPersist(captor.capture());
        List<GenerateTestCasesCommand> commands = captor.getAllValues();
        assertThat(commands).extracting(GenerateTestCasesCommand::getPageUrl)
                .containsExactly("/home/report", "/home/task");
        assertThat(commands).extracting(GenerateTestCasesCommand::getModuleName)
                .containsExactly("报工管理", "我的任务");
        assertThat(commands.get(0).getRequirement()).isEqualTo("覆盖分支、边界与异常");
        assertThat(commands).allSatisfy(command -> {
            assertThat(command.getMaxCases()).isEqualTo(5);
            assertThat(command.getPreview()).isFalse();
            assertThat(command.getScopes()).hasSize(1);
            assertThat(command.getScopes().get(0).getScopePathPattern()).isEqualTo(command.getPageUrl());
        });
        verify(statePort).markGenerated(7L, null);
        verifyNoInteractions(alertPort);
    }

    /**
     * 生成成功后把新增用例补写为分析关联
     */
    @Test
    @DisplayName("生成成功后回写新增用例分析关联")
    void shouldLinkGeneratedCasesToAnalysis() {
        when(targetQueryPort.resolveTargets(7L)).thenReturn(List.of(target("/home/report", "报工管理")));
        TestCaseGenerationVO result = mock(TestCaseGenerationVO.class);
        GeneratedTestCaseVO first = mock(GeneratedTestCaseVO.class);
        GeneratedTestCaseVO second = mock(GeneratedTestCaseVO.class);
        when(first.getId()).thenReturn("101");
        when(second.getId()).thenReturn("102");
        when(result.getTestCases()).thenReturn(List.of(first, second));
        when(generateHandler.generateAndPersist(any())).thenReturn(result);

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isEqualTo(2);
        verify(affectedCaseSelectionPort).linkGeneratedCases(7L, List.of(101L, 102L));
        verify(statePort).markGenerated(7L, null);
    }

    /**
     * 超过单次分析目标上限时只处理前 5 个页面
     */
    @Test
    @DisplayName("超过页面目标上限时只处理前五个")
    void shouldLimitTargetsToMaxPerAnalysis() {
        List<ChangeCaseTarget> targets = new ArrayList<>();
        for (int index = 1; index <= 6; index++) {
            targets.add(target("/home/page" + index, "模块" + index));
        }
        when(targetQueryPort.resolveTargets(7L)).thenReturn(targets);
        TestCaseGenerationVO generatedResult = resultWithCount(1);
        when(generateHandler.generateAndPersist(any())).thenReturn(generatedResult);

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isEqualTo(5);
        verify(generateHandler, times(5)).generateAndPersist(any());
        verify(statePort).markGenerated(7L, null);
        verifyNoInteractions(alertPort);
    }

    /**
     * 部分页面失败时继续生成其余页面，记录告警摘要并上报告警
     */
    @Test
    @DisplayName("部分页面失败时记录告警摘要并告警")
    void shouldMarkGeneratedWithWarningWhenPartialTargetFails() {
        when(targetQueryPort.resolveTargets(7L)).thenReturn(List.of(
                target("/home/report", "报工管理"),
                target("/home/task", "我的任务")));
        TestCaseGenerationVO generatedResult = resultWithCount(2);
        when(generateHandler.generateAndPersist(any()))
                .thenReturn(generatedResult)
                .thenThrow(new BusinessException(ErrorCode.AI_SERVICE_UNAVAILABLE, "AI 服务不可用"));

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isEqualTo(2);
        ArgumentCaptor<String> warningCaptor = ArgumentCaptor.forClass(String.class);
        verify(statePort).markGenerated(eq(7L), warningCaptor.capture());
        assertThat(warningCaptor.getValue())
                .contains("部分页面生成失败（1/2）")
                .contains("/home/task")
                .contains("AI 服务不可用");
        verify(alertPort).alert(eq(7L), eq(warningCaptor.getValue()));
        verify(statePort, never()).markFailed(any(), any());
    }

    /**
     * 全部页面失败时标记 failed 并上报告警
     */
    @Test
    @DisplayName("全部页面失败时标记 failed 并告警")
    void shouldMarkFailedAndAlertWhenAllTargetsFail() {
        when(targetQueryPort.resolveTargets(7L)).thenReturn(List.of(
                target("/home/report", "报工管理"),
                target("/home/task", "我的任务")));
        when(generateHandler.generateAndPersist(any()))
                .thenThrow(new IllegalStateException("模型响应非法"))
                .thenThrow(new IllegalStateException("模型超时"));

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isZero();
        ArgumentCaptor<String> reasonCaptor = ArgumentCaptor.forClass(String.class);
        verify(statePort).markFailed(eq(7L), reasonCaptor.capture());
        assertThat(reasonCaptor.getValue())
                .contains("全部页面生成失败（2/2）")
                .contains("模型响应非法")
                .contains("模型超时");
        verify(alertPort).alert(eq(7L), eq(reasonCaptor.getValue()));
        verify(statePort, never()).markGenerated(any(), any());
    }

    /**
     * 目标解析等意外异常时标记 failed 并告警，且异常不向外抛出
     */
    @Test
    @DisplayName("意外异常时标记 failed 并告警且吞掉异常")
    void shouldMarkFailedAndAlertWhenUnexpectedExceptionThrown() {
        when(targetQueryPort.resolveTargets(7L)).thenThrow(new IllegalStateException("目标解析失败"));

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isZero();
        ArgumentCaptor<String> reasonCaptor = ArgumentCaptor.forClass(String.class);
        verify(statePort).markFailed(eq(7L), reasonCaptor.capture());
        assertThat(reasonCaptor.getValue()).contains("自动生成用例异常").contains("目标解析失败");
        verify(alertPort).alert(eq(7L), eq(reasonCaptor.getValue()));
    }

    /**
     * 告警通道异常不影响状态回写与主流程
     */
    @Test
    @DisplayName("告警通道异常时仍完成状态回写")
    void shouldNotBreakWhenAlertChannelThrows() {
        when(targetQueryPort.resolveTargets(7L)).thenReturn(List.of(target("/home/report", "报工管理")));
        when(generateHandler.generateAndPersist(any())).thenThrow(new IllegalStateException("生成失败"));
        org.mockito.Mockito.doThrow(new IllegalStateException("告警通道不可用"))
                .when(alertPort).alert(eq(7L), any());

        int created = handler.generateForAnalysis(7L);

        assertThat(created).isZero();
        verify(statePort).markFailed(eq(7L), org.mockito.ArgumentMatchers.contains("全部页面生成失败"));
        verify(alertPort).alert(eq(7L), org.mockito.ArgumentMatchers.contains("全部页面生成失败"));
    }

    /**
     * 构造页面目标
     */
    private ChangeCaseTarget target(String pageUrl, String moduleName) {
        return new ChangeCaseTarget(pageUrl, "变更影响页面：" + pageUrl, moduleName,
                "覆盖分支、边界与异常", List.of("src/views/Report.vue"));
    }

    /**
     * 构造指定用例数量的生成结果
     */
    private TestCaseGenerationVO resultWithCount(int count) {
        TestCaseGenerationVO result = mock(TestCaseGenerationVO.class);
        List<GeneratedTestCaseVO> testCases = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            testCases.add(mock(GeneratedTestCaseVO.class));
        }
        when(result.getTestCases()).thenReturn(testCases);
        return result;
    }
}
