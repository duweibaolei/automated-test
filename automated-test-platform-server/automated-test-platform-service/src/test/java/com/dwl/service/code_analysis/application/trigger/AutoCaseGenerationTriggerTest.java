package com.dwl.service.code_analysis.application.trigger;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.SourceType;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.*;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import com.dwl.service.code_analysis.application.command.analysis.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.AdjustRiskLevelCommandHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.AffectedScopeSelectionCommandHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.CreateChangeAnalysisCommandHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.CreateRegressionTaskCommandHandler;
import com.dwl.service.code_analysis.application.handler.webhook.GitWebhookCommitProcessor;
import com.dwl.service.code_analysis.application.handler.webhook.GitWebhookCommandHandler;
import com.dwl.service.code_analysis.application.port.AiRiskAssessmentPort;
import com.dwl.service.code_analysis.application.port.EngineAnalysisPort;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import com.dwl.service.code_analysis.application.scheduler.GitPollingScheduler;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisCommandService;
import com.dwl.service.code_analysis.application.support.GitRemoteClient;
import com.dwl.service.code_analysis.application.webhook.GitWebhookPayloadParser;
import com.dwl.service.code_analysis.application.webhook.WebhookSignatureVerifier;
import com.dwl.service.code_analysis.config.GitPollingProperties;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 自动用例生成触发入口一致性测试
 * <p>
 * 手动触发与定时轮询均经同一变更分析命令服务发布完成事件，再由同一生成处理器异步落库；
 * 验证主流程不阻塞、触发来源正确、生成命令与状态回写一致
 *
 * @Author ByDWL
 */
class AutoCaseGenerationTriggerTest {

    private final GitRepositoryInfoPort gitRepositoryInfoPort = mock(GitRepositoryInfoPort.class);
    private final GitCommitRepository gitCommitRepository = mock(GitCommitRepository.class);
    private final ChangeAnalysisRepository changeAnalysisRepository = mock(ChangeAnalysisRepository.class);
    private final EngineAnalysisPort engineAnalysisPort = mock(EngineAnalysisPort.class);
    private final AiRiskAssessmentPort aiRiskAssessmentPort = mock(AiRiskAssessmentPort.class);
    private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);
    private final WebhookSignatureVerifier signatureVerifier = mock(WebhookSignatureVerifier.class);
    private final GitWebhookPayloadParser payloadParser = mock(GitWebhookPayloadParser.class);
    private final IndependentTransactionExecutor independentTransactionExecutor =
            mock(IndependentTransactionExecutor.class);
    private final GitRemoteClient remoteClient = mock(GitRemoteClient.class);
    private final ChangeCaseTargetQueryPort targetQueryPort = mock(ChangeCaseTargetQueryPort.class);
    private final ChangeCaseGenerationStatePort statePort = mock(ChangeCaseGenerationStatePort.class);
    private final GenerateTestCasesCommandHandler generateTestCasesCommandHandler =
            mock(GenerateTestCasesCommandHandler.class);
    private final CaseGenerationAlertPort alertPort = mock(CaseGenerationAlertPort.class);
    private final AffectedCaseSelectionPort affectedCaseSelectionPort = mock(AffectedCaseSelectionPort.class);

    private final AtomicLong idGenerator = new AtomicLong(1001L);
    private final Map<Long, ChangeAnalysis> analysesById = new java.util.HashMap<>();

    private ChangeAnalysisCommandService commandService;
    private ChangeCaseGenerationHandler generationHandler;
    private GitPollingScheduler scheduler;

    @BeforeEach
    void setUp() {
        GitRepositoryInfo repository = new GitRepositoryInfo(1L, "https://example.com/repo.git",
                "master", "none", "credential-key", "webhook-secret");
        when(gitRepositoryInfoPort.findRepoInfo(1L)).thenReturn(Optional.of(repository));
        when(gitRepositoryInfoPort.findEnabledRepoInfos()).thenReturn(List.of(repository));
        when(gitCommitRepository.findByRepoIdAndCommitHash(eq(1L), anyString()))
                .thenReturn(Optional.empty());
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master"))
                .thenReturn(Optional.empty());
        when(gitCommitRepository.save(any(GitCommit.class))).thenAnswer(invocation -> {
            GitCommit commit = invocation.getArgument(0, GitCommit.class);
            commit.setId(700L);
            return commit;
        });
        when(independentTransactionExecutor.execute(any())).thenAnswer(
                invocation -> ((Supplier<?>) invocation.getArgument(0)).get());
        when(payloadParser.parseCommitTime(any())).thenReturn(LocalDateTime.of(2026, 12, 22, 10, 0));
        when(payloadParser.parse(any())).thenReturn(payload());
        when(signatureVerifier.verify(any(), anyString(), any())).thenReturn(true);

        when(changeAnalysisRepository.countByAnalysisNoPrefix(anyString())).thenReturn(0L);
        when(changeAnalysisRepository.findAnalysisIdByCommitId(any())).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            ChangeAnalysis analysis = invocation.getArgument(0, ChangeAnalysis.class);
            analysis.setId(idGenerator.getAndIncrement());
            analysesById.put(analysis.getId(), analysis);
            return analysis;
        }).when(changeAnalysisRepository).save(any(ChangeAnalysis.class));
        when(engineAnalysisPort.analyze(any())).thenReturn(EngineAnalysisResult.builder()
                .riskLevel("medium")
                .summary("登录链路发生变更")
                .testSuggestion("验证登录成功、参数边界与异常分支")
                .changedFiles(2)
                .additions(10)
                .deletions(2)
                .build());
        when(aiRiskAssessmentPort.assess(any())).thenReturn(Optional.empty());

        when(targetQueryPort.resolveTargets(anyLong())).thenAnswer(invocation -> {
            ChangeAnalysis analysis = analysesById.get(invocation.getArgument(0, Long.class));
            String requirement = analysis.getAiTestSuggestion() + "；触发来源=" + analysis.getTriggerSource();
            return List.of(new ChangeCaseTarget("/login", "变更影响页面：/login", "login",
                    requirement, List.of("web/src/pages/Login.vue")));
        });
        when(statePort.claim(anyLong())).thenReturn(true);
        TestCaseGenerationVO generatedResult = resultWithCount(4);
        when(generateTestCasesCommandHandler.generateAndPersist(any())).thenReturn(generatedResult);

        CreateChangeAnalysisCommandHandler createHandler = new CreateChangeAnalysisCommandHandler(
                gitRepositoryInfoPort, changeAnalysisRepository, engineAnalysisPort,
                aiRiskAssessmentPort, eventPublisher);
        commandService = new ChangeAnalysisCommandService(
                createHandler,
                mock(AdjustRiskLevelCommandHandler.class),
                mock(CreateRegressionTaskCommandHandler.class),
                mock(AffectedScopeSelectionCommandHandler.class));
        GitWebhookCommitProcessor commitProcessor = new GitWebhookCommitProcessor(
                gitCommitRepository, changeAnalysisRepository, commandService, payloadParser,
                independentTransactionExecutor);
        GitWebhookCommandHandler webhookHandler = new GitWebhookCommandHandler(
                gitRepositoryInfoPort, signatureVerifier, payloadParser, commitProcessor);
        GitPollingProperties properties = new GitPollingProperties();
        properties.setEnabled(true);
        properties.setWorkDir("./target/git-polling-trigger-test");
        properties.setFetchTimeoutSeconds(5);
        properties.setMaxCommitsPerRepo(10);
        scheduler = new GitPollingScheduler(properties, gitRepositoryInfoPort,
                gitCommitRepository, webhookHandler) {
            @Override
            protected GitRemoteClient createRemoteClient() {
                return remoteClient;
            }
        };
        generationHandler = new ChangeCaseGenerationHandler(
                targetQueryPort, statePort, generateTestCasesCommandHandler, alertPort,
                affectedCaseSelectionPort);
    }

    /**
     * 手动与定时触发均先发布完成事件，且生成阶段由同一入口产生一致结果
     */
    @Test
    @DisplayName("手动与定时触发共用生成入口并保持生成结果一致")
    void shouldGenerateConsistentlyForManualAndScheduledTriggers() throws Exception {
        Long manualAnalysisId = commandService.create(manualCommand());
        ChangeAnalysisCompletedEvent manualEvent = lastEvent();

        when(remoteClient.fetchBranchHeads(anyString(), anyString(), anyString()))
                .thenReturn(Map.of("master", "scheduled-head"));
        GitWebhookDTO scheduledPayload = payload();
        scheduledPayload.setCommitHash("scheduled-head");
        when(remoteClient.listNewCommits(anyString(), anyString(), anyString(),
                eq("master"), isNull(), eq(10))).thenReturn(List.of(scheduledPayload));
        scheduler.scan();
        ChangeAnalysisCompletedEvent scheduledEvent = lastEvent();

        assertThat(manualEvent.getTriggerSource()).isEqualTo(SourceType.MANUAL.getCode());
        assertThat(scheduledEvent.getTriggerSource()).isEqualTo(SourceType.SCHEDULED.getCode());
        assertThat(manualAnalysisId).isNotNull();
        assertThat(scheduledEvent.getAnalysisId()).isNotEqualTo(manualAnalysisId);
        // 主流程只发布事件，生成处理器与状态回写不得在触发线程同步执行
        verifyNoInteractions(generateTestCasesCommandHandler, statePort, targetQueryPort, alertPort);

        int manualCreated = generationHandler.generateForAnalysis(manualEvent.getAnalysisId());
        int scheduledCreated = generationHandler.generateForAnalysis(scheduledEvent.getAnalysisId());

        assertThat(manualCreated).isEqualTo(4);
        assertThat(scheduledCreated).isEqualTo(4);
        ArgumentCaptor<GenerateTestCasesCommand> commandCaptor =
                ArgumentCaptor.forClass(GenerateTestCasesCommand.class);
        verify(generateTestCasesCommandHandler, times(2)).generateAndPersist(commandCaptor.capture());
        List<GenerateTestCasesCommand> commands = commandCaptor.getAllValues();
        assertThat(commands).extracting(GenerateTestCasesCommand::getPageUrl)
                .containsExactly("/login", "/login");
        assertThat(commands).extracting(GenerateTestCasesCommand::getModuleName)
                .containsExactly("login", "login");
        assertThat(commands).extracting(GenerateTestCasesCommand::getMaxCases)
                .containsExactly(5, 5);
        assertThat(commands).allSatisfy(command -> {
            assertThat(command.getPreview()).isFalse();
            assertThat(command.getScopes()).hasSize(1);
            assertThat(command.getScopes().getFirst().getScopePathPattern()).isEqualTo("/login");
        });
        assertThat(commands.get(0).getRequirement()).contains("触发来源=manual");
        assertThat(commands.get(1).getRequirement()).contains("触发来源=scheduled");
        verify(statePort).markGenerated(eq(manualAnalysisId), isNull());
        verify(statePort).markGenerated(eq(scheduledEvent.getAnalysisId()), isNull());
        verify(statePort, never()).markFailed(anyLong(), any());
        verifyNoInteractions(alertPort);
    }

    /**
     * 构造手动触发命令
     *
     * @return 创建变更分析命令
     */
    private CreateChangeAnalysisCommand manualCommand() {
        return CreateChangeAnalysisCommand.builder()
                .repoId(1L)
                .branch("master")
                .startCommitHash("manual-base")
                .endCommitHash("manual-head")
                .triggerSource(SourceType.MANUAL.getCode())
                .triggerUserId(99L)
                .commitMessage("手动作业触发分析")
                .manualDescription("重点验证登录失败与参数边界分支")
                .changedFiles(1)
                .additions(5)
                .deletions(1)
                .build();
    }

    /**
     * 读取最近一次发布的完成事件
     *
     * @return 变更分析完成事件
     */
    private ChangeAnalysisCompletedEvent lastEvent() {
        ArgumentCaptor<DomainEvent> eventCaptor = ArgumentCaptor.forClass(DomainEvent.class);
        verify(eventPublisher, org.mockito.Mockito.atLeastOnce()).publish(eventCaptor.capture());
        DomainEvent event = eventCaptor.getAllValues().getLast();
        assertThat(event).isInstanceOf(ChangeAnalysisCompletedEvent.class);
        return (ChangeAnalysisCompletedEvent) event;
    }

    /**
     * 构造定时轮询使用的提交载荷
     *
     * @return Webhook 载荷
     */
    private GitWebhookDTO payload() {
        GitWebhookDTO payload = new GitWebhookDTO();
        payload.setCommitHash("abc123");
        payload.setBranch("master");
        payload.setAuthorName("author");
        payload.setAuthorEmail("author@example.com");
        payload.setCommitMessage("定时轮询发现提交");
        payload.setCommitTime("2026-12-22 10:00:00");
        payload.setChangedFiles(1);
        payload.setAdditions(5);
        payload.setDeletions(1);
        return payload;
    }

    /**
     * 构造指定数量用例的生成结果
     *
     * @param count 用例数量
     * @return 生成结果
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
