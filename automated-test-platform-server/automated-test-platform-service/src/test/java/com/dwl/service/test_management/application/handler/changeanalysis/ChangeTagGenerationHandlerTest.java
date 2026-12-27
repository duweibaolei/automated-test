package com.dwl.service.test_management.application.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.port.AnalysisRiskQueryPort;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 变更分析用例标签自动生成处理器测试
 * <p>
 * 覆盖场景、风险、来源与模块标签的创建与绑定，以及无关联用例时跳过
 *
 * @Author ByDWL
 */
class ChangeTagGenerationHandlerTest {

    private final AffectedCaseSelectionPort affectedCaseSelectionPort = mock(AffectedCaseSelectionPort.class);
    private final TestCaseRepository testCaseRepository = mock(TestCaseRepository.class);
    private final CaseTagRepository caseTagRepository = mock(CaseTagRepository.class);
    private final AnalysisRiskQueryPort analysisRiskQueryPort = mock(AnalysisRiskQueryPort.class);

    private final ChangeTagGenerationHandler handler = new ChangeTagGenerationHandler(
            affectedCaseSelectionPort, testCaseRepository, caseTagRepository, analysisRiskQueryPort);

    private final AtomicLong tagIdGenerator = new AtomicLong(500L);

    @BeforeEach
    void setUp() {
        when(caseTagRepository.findByTagName(any())).thenReturn(null);
        when(caseTagRepository.save(any())).thenAnswer(invocation -> {
            CaseTag tag = invocation.getArgument(0);
            tag.setId(tagIdGenerator.incrementAndGet());
            return tag;
        });
    }

    @Test
    @DisplayName("按场景、风险、来源与模块四个维度创建并绑定标签")
    void shouldCreateAndBindStandardTags() {
        when(affectedCaseSelectionPort.findSelectedCaseIds(7L)).thenReturn(List.of(101L, 102L));
        TestCase aiCase = testCase(101L, "登录模块", "llm");
        TestCase manualCase = testCase(102L, "登录模块", null);
        when(testCaseRepository.findByIds(List.of(101L, 102L))).thenReturn(List.of(aiCase, manualCase));
        when(analysisRiskQueryPort.findEffectiveRiskLevel(7L)).thenReturn(Optional.of("high"));

        int bound = handler.generateForAnalysis(7L);

        assertThat(bound).isEqualTo(7);
        ArgumentCaptor<CaseTag> tagCaptor = ArgumentCaptor.forClass(CaseTag.class);
        verify(caseTagRepository, times(4)).save(tagCaptor.capture());
        assertThat(tagCaptor.getAllValues())
                .extracting(CaseTag::getTagName, CaseTag::getCategory)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("变更回归", "scene"),
                        org.assertj.core.groups.Tuple.tuple("高风险", "risk"),
                        org.assertj.core.groups.Tuple.tuple("AI生成", "source"),
                        org.assertj.core.groups.Tuple.tuple("模块-登录模块", "module"));
        verify(testCaseRepository, times(4)).addTagRelations(eq(101L), anyList());
        verify(testCaseRepository, times(3)).addTagRelations(eq(102L), anyList());
    }

    @Test
    @DisplayName("已存在的标签直接复用不重复创建")
    void shouldReuseExistingTags() {
        when(affectedCaseSelectionPort.findSelectedCaseIds(7L)).thenReturn(List.of(101L));
        when(testCaseRepository.findByIds(List.of(101L)))
                .thenReturn(List.of(testCase(101L, "登录模块", "llm")));
        CaseTag existing = mock(CaseTag.class);
        when(existing.getId()).thenReturn(9L);
        when(caseTagRepository.findByTagName(any())).thenReturn(existing);
        when(analysisRiskQueryPort.findEffectiveRiskLevel(7L)).thenReturn(Optional.empty());

        int bound = handler.generateForAnalysis(7L);

        assertThat(bound).isEqualTo(3);
        verify(caseTagRepository, never()).save(any());
        verify(testCaseRepository, times(3)).addTagRelations(101L, List.of(9L));
    }

    @Test
    @DisplayName("没有关联用例时跳过打标")
    void shouldSkipWhenNoSelectedCases() {
        when(affectedCaseSelectionPort.findSelectedCaseIds(7L)).thenReturn(List.of());

        int bound = handler.generateForAnalysis(7L);

        assertThat(bound).isZero();
        verifyNoInteractions(testCaseRepository, caseTagRepository, analysisRiskQueryPort);
    }

    @Test
    @DisplayName("缺少分析 ID 时跳过打标")
    void shouldSkipWhenAnalysisIdMissing() {
        int bound = handler.generateForAnalysis(null);

        assertThat(bound).isZero();
        verifyNoInteractions(affectedCaseSelectionPort, testCaseRepository, caseTagRepository);
    }

    private TestCase testCase(Long id, String moduleName, String generationSource) {
        TestCase testCase = new TestCase();
        testCase.setId(id);
        testCase.setModuleName(moduleName);
        testCase.setGenerationSource(generationSource);
        return testCase;
    }
}
