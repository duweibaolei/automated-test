package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.SourceType;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.service.code_analysis.application.command.analysis.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.port.AiRiskAssessmentPort;
import com.dwl.service.code_analysis.application.port.EngineAnalysisPort;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.CreateChangeAnalysisCommandHandler;

/**
 * 创建变更分析处理器变更规模落库测试
 * <p>
 * 引擎 ComputeDiff 已给出真实 diff 统计时，规模必须落引擎结果；
 * 只有引擎未取到 diff 时才回退命令入参，否则规模列会恒为 0 并被展示成「规模未知」。
 *
 * @Author ByDWL
 */
class CreateChangeAnalysisCommandHandlerTest {

    private final GitRepositoryInfoPort gitRepositoryInfoPort = mock(GitRepositoryInfoPort.class);
    private final ChangeAnalysisRepository changeAnalysisRepository = mock(ChangeAnalysisRepository.class);
    private final EngineAnalysisPort engineAnalysisPort = mock(EngineAnalysisPort.class);
    private final AiRiskAssessmentPort aiRiskAssessmentPort = mock(AiRiskAssessmentPort.class);
    private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);

    private final CreateChangeAnalysisCommandHandler handler = new CreateChangeAnalysisCommandHandler(
            gitRepositoryInfoPort, changeAnalysisRepository, engineAnalysisPort, aiRiskAssessmentPort, eventPublisher);

    /**
     * 引擎已返回 2 个文件 +3/-1 时应落引擎统计
     */
    @Test
    void shouldPersistEngineDiffScale() {
        givenRepository();
        when(engineAnalysisPort.analyze(any())).thenReturn(EngineAnalysisResult.builder()
                .riskLevel("medium")
                .summary("变更 2 个文件")
                .testSuggestion("回归登录链路")
                .changedFiles(2)
                .additions(3)
                .deletions(1)
                .build());
        when(aiRiskAssessmentPort.assess(any())).thenReturn(Optional.empty());

        handler.handle(command(0, 0, 0));

        ChangeAnalysis saved = captureSaved();
        assertThat(saved.getChangedFiles()).isEqualTo(2);
        assertThat(saved.getAdditions()).isEqualTo(3);
        assertThat(saved.getDeletions()).isEqualTo(1);
    }

    /**
     * 引擎未取到 diff 时应回退命令入参
     */
    @Test
    void shouldFallbackToCommandScaleWhenEngineMissesDiff() {
        givenRepository();
        when(engineAnalysisPort.analyze(any())).thenReturn(EngineAnalysisResult.builder()
                .riskLevel("low")
                .summary("引擎未返回差异统计")
                .testSuggestion("回归用例")
                .build());
        when(aiRiskAssessmentPort.assess(any())).thenReturn(Optional.empty());

        handler.handle(command(5, 8, 2));

        ChangeAnalysis saved = captureSaved();
        assertThat(saved.getChangedFiles()).isEqualTo(5);
        assertThat(saved.getAdditions()).isEqualTo(8);
        assertThat(saved.getDeletions()).isEqualTo(2);
    }

    /**
     * 引擎与命令都没有规模时应落 0，不能抛 NPE
     */
    @Test
    void shouldPersistZeroWhenEngineAndCommandScaleBothMissing() {
        givenRepository();
        when(engineAnalysisPort.analyze(any())).thenReturn(EngineAnalysisResult.builder()
                .riskLevel("low")
                .summary("引擎未返回差异统计")
                .testSuggestion("回归用例")
                .build());
        when(aiRiskAssessmentPort.assess(any())).thenReturn(Optional.empty());

        handler.handle(command(null, null, null));

        ChangeAnalysis saved = captureSaved();
        assertThat(saved.getChangedFiles()).isZero();
        assertThat(saved.getAdditions()).isZero();
        assertThat(saved.getDeletions()).isZero();
    }

    /**
     * AI 风险评估抛异常时不得阻断分析创建，保留引擎风险等级
     */
    @Test
    void shouldKeepEngineRiskWhenAiAssessmentThrows() {
        givenRepository();
        when(engineAnalysisPort.analyze(any())).thenReturn(EngineAnalysisResult.builder()
                .riskLevel("high")
                .summary("变更 2 个文件")
                .testSuggestion("回归登录链路")
                .changedFiles(2)
                .additions(3)
                .deletions(1)
                .build());
        when(aiRiskAssessmentPort.assess(any())).thenThrow(new IllegalStateException("AI 响应缺少 riskLevel"));

        handler.handle(command(0, 0, 0));

        ChangeAnalysis saved = captureSaved();
        assertThat(saved.getRiskLevel()).isEqualTo("high");
        assertThat(saved.getChangedFiles()).isEqualTo(2);
    }

    /**
     * 构造分析命令
     *
     * @param changedFiles 变更文件数
     * @param additions    新增行数
     * @param deletions    删除行数
     * @return 创建变更分析命令
     */
    private CreateChangeAnalysisCommand command(Integer changedFiles, Integer additions, Integer deletions) {
        return CreateChangeAnalysisCommand.builder()
                .repoId(1L)
                .branch("master")
                .startCommitHash("a1b2c3")
                .endCommitHash("d4e5f6")
                .triggerSource(SourceType.MANUAL.getCode())
                .changedFiles(changedFiles)
                .additions(additions)
                .deletions(deletions)
                .build();
    }

    /**
     * 准备仓库与仓储桩
     */
    private void givenRepository() {
        when(gitRepositoryInfoPort.findRepoInfo(1L)).thenReturn(Optional.of(
                new GitRepositoryInfo(1L, "https://example.com/repo.git", "master", "none", "", null)));
    }

    /**
     * 取出保存的聚合根
     *
     * @return 保存的变更分析
     */
    private ChangeAnalysis captureSaved() {
        ArgumentCaptor<ChangeAnalysis> captor = ArgumentCaptor.forClass(ChangeAnalysis.class);
        verify(changeAnalysisRepository).save(captor.capture());
        return captor.getValue();
    }
}
