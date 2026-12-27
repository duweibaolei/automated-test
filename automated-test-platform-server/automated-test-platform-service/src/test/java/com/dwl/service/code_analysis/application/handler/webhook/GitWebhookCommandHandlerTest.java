package com.dwl.service.code_analysis.application.handler.webhook;

import com.dwl.common.exception.BusinessException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import com.dwl.service.code_analysis.application.command.analysis.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.command.analysis.GitWebhookCommand;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisCommandService;
import com.dwl.service.code_analysis.application.webhook.GitWebhookPayloadParser;
import com.dwl.service.code_analysis.application.webhook.WebhookSignatureVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Git Webhook 接收命令处理器测试
 * <p>
 * 覆盖重复推送幂等、并发推送撞唯一键后的冲突回查与首次推送触发分析三条路径
 *
 * @Author ByDWL
 */
class GitWebhookCommandHandlerTest {

    private final GitRepositoryInfoPort gitRepositoryInfoPort = mock(GitRepositoryInfoPort.class);
    private final GitCommitRepository gitCommitRepository = mock(GitCommitRepository.class);
    private final ChangeAnalysisRepository changeAnalysisRepository = mock(ChangeAnalysisRepository.class);
    private final ChangeAnalysisCommandService changeAnalysisCommandService =
            mock(ChangeAnalysisCommandService.class);
    private final WebhookSignatureVerifier signatureVerifier = mock(WebhookSignatureVerifier.class);
    private final GitWebhookPayloadParser payloadParser = mock(GitWebhookPayloadParser.class);
    private final IndependentTransactionExecutor independentTransactionExecutor =
            mock(IndependentTransactionExecutor.class);

    private final GitWebhookCommitProcessor commitProcessor = new GitWebhookCommitProcessor(
            gitCommitRepository, changeAnalysisRepository, changeAnalysisCommandService,
            payloadParser, independentTransactionExecutor);

    private final GitWebhookCommandHandler handler = new GitWebhookCommandHandler(
            gitRepositoryInfoPort, signatureVerifier, payloadParser, commitProcessor);

    /**
     * 准备通用桩：仓库、验签、载荷解析与独立事务执行器
     */
    @BeforeEach
    void setUp() {
        when(gitRepositoryInfoPort.findRepoInfo(1L)).thenReturn(Optional.of(
                new GitRepositoryInfo(1L, "https://example.com/repo.git", "master", "none",
                        "credential-key", "webhook-secret")));
        when(signatureVerifier.verify(any(), anyString(), any())).thenReturn(true);
        when(payloadParser.parse(any())).thenReturn(payload());
        /* 独立事务执行器直接执行动作，聚焦冲突恢复逻辑本身 */
        when(independentTransactionExecutor.execute(any())).thenAnswer(
                invocation -> ((Supplier<?>) invocation.getArgument(0)).get());
    }

    /**
     * 首次推送应保存提交并以当前提交作为空差异基线触发变更分析
     */
    @Test
    @DisplayName("首次推送以当前提交作为空差异基线触发分析")
    void shouldCreateAnalysisOnFirstPush() {
        when(gitCommitRepository.findByRepoIdAndCommitHash(1L, "abc123")).thenReturn(Optional.empty());
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master")).thenReturn(Optional.empty());
        when(gitCommitRepository.save(any(GitCommit.class))).thenAnswer(invocation -> {
            GitCommit saved = invocation.getArgument(0, GitCommit.class);
            saved.setId(700L);
            return saved;
        });
        when(changeAnalysisCommandService.create(any(CreateChangeAnalysisCommand.class)))
                .thenAnswer(invocation -> {
                    CreateChangeAnalysisCommand command = invocation.getArgument(0);
                    assertThat(command.getCommitId()).isEqualTo(700L);
                    return 900L;
                });

        Long analysisId = handler.handle(command());

        assertThat(analysisId).isEqualTo(900L);
        ArgumentCaptor<CreateChangeAnalysisCommand> commandCaptor =
                ArgumentCaptor.forClass(CreateChangeAnalysisCommand.class);
        verify(gitCommitRepository).save(any(GitCommit.class));
        verify(changeAnalysisCommandService).create(commandCaptor.capture());
        CreateChangeAnalysisCommand captured = commandCaptor.getValue();
        assertThat(captured.getTriggerSource()).isEqualTo("auto");
        assertThat(captured.getStartCommitHash()).isEqualTo("abc123");
        assertThat(captured.getEndCommitHash()).isEqualTo("abc123");
    }

    /**
     * 已有历史提交时，定时轮询应以最近一次提交作为起始基线
     */
    @Test
    @DisplayName("已有历史提交时以最近提交作为起始基线")
    void shouldUseLatestCommitAsBaselineWhenPresent() {
        GitCommit previous = GitCommit.create(1L, "prev000", "master", "author",
                "author@example.com", "上一提交", null, 1, 1, 1, "scheduled");
        previous.setId(701L);
        when(gitCommitRepository.findByRepoIdAndCommitHash(1L, "abc123")).thenReturn(Optional.empty());
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master")).thenReturn(Optional.of(previous));
        when(gitCommitRepository.save(any(GitCommit.class))).thenAnswer(invocation -> {
            GitCommit saved = invocation.getArgument(0, GitCommit.class);
            saved.setId(700L);
            return saved;
        });
        when(changeAnalysisCommandService.create(any(CreateChangeAnalysisCommand.class))).thenReturn(900L);

        Long analysisId = handler.handlePayload(1L, payload());

        assertThat(analysisId).isEqualTo(900L);
        ArgumentCaptor<CreateChangeAnalysisCommand> commandCaptor =
                ArgumentCaptor.forClass(CreateChangeAnalysisCommand.class);
        verify(changeAnalysisCommandService).create(commandCaptor.capture());
        assertThat(commandCaptor.getValue().getStartCommitHash()).isEqualTo("prev000");
        assertThat(commandCaptor.getValue().getEndCommitHash()).isEqualTo("abc123");
    }

    /**
     * 定时轮询入口应使用定时触发来源创建分析
     */
    @Test
    @DisplayName("定时轮询入口记录定时触发来源")
    void shouldUseScheduledTriggerSourceForPollingPayload() {
        when(gitCommitRepository.findByRepoIdAndCommitHash(1L, "abc123")).thenReturn(Optional.empty());
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master")).thenReturn(Optional.empty());
        when(gitCommitRepository.save(any(GitCommit.class))).thenAnswer(invocation -> {
            GitCommit saved = invocation.getArgument(0, GitCommit.class);
            saved.setId(700L);
            return saved;
        });
        when(changeAnalysisCommandService.create(any(CreateChangeAnalysisCommand.class)))
                .thenReturn(900L);

        Long analysisId = handler.handlePayload(1L, payload());

        assertThat(analysisId).isEqualTo(900L);
        ArgumentCaptor<CreateChangeAnalysisCommand> commandCaptor =
                ArgumentCaptor.forClass(CreateChangeAnalysisCommand.class);
        ArgumentCaptor<GitCommit> commitCaptor = ArgumentCaptor.forClass(GitCommit.class);
        verify(gitCommitRepository).save(commitCaptor.capture());
        verify(changeAnalysisCommandService).create(commandCaptor.capture());
        assertThat(commitCaptor.getValue().getTriggerSource()).isEqualTo("scheduled");
        assertThat(commandCaptor.getValue().getTriggerSource()).isEqualTo("scheduled");
    }

    /**
     * 重复推送时应直接返回已有分析 ID，不再触发分析
     */
    @Test
    @DisplayName("重复推送返回已有分析 ID")
    void shouldReturnExistingAnalysisOnDuplicatePush() {
        GitCommit existing = savedCommit();
        when(gitCommitRepository.findByRepoIdAndCommitHash(1L, "abc123"))
                .thenReturn(Optional.of(existing));
        when(changeAnalysisRepository.findAnalysisIdByCommitId(700L))
                .thenReturn(Optional.of(900L));

        Long analysisId = handler.handle(command());

        assertThat(analysisId).isEqualTo(900L);
        verify(gitCommitRepository, never()).save(any(GitCommit.class));
        verify(changeAnalysisCommandService, never()).create(any());
    }

    /**
     * 并发推送撞唯一键时应回查已有提交并复用其 ID 触发分析
     */
    @Test
    @DisplayName("并发冲突回查已有提交并复用其 ID")
    void shouldReuseExistingCommitWhenUniqueKeyConflicts() {
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master")).thenReturn(Optional.empty());
        when(gitCommitRepository.save(any(GitCommit.class)))
                .thenThrow(new DuplicateKeyException("uk_repo_hash 冲突"));
        /* 两次调用依次返回：幂等判定未命中、冲突回查命中并发方提交 */
        when(gitCommitRepository.findByRepoIdAndCommitHash(1L, "abc123"))
                .thenReturn(Optional.empty(), Optional.of(savedCommit()));
        when(changeAnalysisCommandService.create(any(CreateChangeAnalysisCommand.class)))
                .thenAnswer(invocation -> {
                    CreateChangeAnalysisCommand command = invocation.getArgument(0);
                    assertThat(command.getCommitId()).isEqualTo(700L);
                    return 900L;
                });

        Long analysisId = handler.handle(command());

        assertThat(analysisId).isEqualTo(900L);
        verify(changeAnalysisCommandService).create(any(CreateChangeAnalysisCommand.class));
    }

    /**
     * 冲突后回查不到提交时应原样上抛唯一键异常
     */
    @Test
    @DisplayName("冲突后回查不到提交时上抛异常")
    void shouldRethrowWhenConflictLookupMissing() {
        when(gitCommitRepository.findByRepoIdAndCommitHash(1L, "abc123"))
                .thenReturn(Optional.empty(), Optional.empty());
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master")).thenReturn(Optional.empty());
        DuplicateKeyException conflict = new DuplicateKeyException("uk_repo_hash 冲突");
        when(gitCommitRepository.save(any(GitCommit.class))).thenThrow(conflict);

        assertThatThrownBy(() -> handler.handle(command())).isSameAs(conflict);
        verify(changeAnalysisCommandService, never()).create(any());
    }

    /**
     * 未配置签名密钥时应拒绝请求
     */
    @Test
    @DisplayName("未配置签名密钥时拒绝请求")
    void shouldRejectWhenWebhookSecretMissing() {
        when(gitRepositoryInfoPort.findRepoInfo(1L)).thenReturn(Optional.of(
                new GitRepositoryInfo(1L, "https://example.com/repo.git", "master", "none",
                        null, null)));

        assertThatThrownBy(() -> handler.handle(command()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("未配置 Webhook 签名密钥");
        verify(signatureVerifier, never()).verify(any(), anyString(), any());
        verify(payloadParser, never()).parse(any());
    }

    /**
     * 构造已入库的提交聚合
     *
     * @return 提交聚合
     */
    private GitCommit savedCommit() {
        GitCommit commit = GitCommit.create(1L, "abc123", "master", "author",
                "author@example.com", "提交说明", null, 1, 1, 1, "auto");
        commit.setId(700L);
        return commit;
    }

    /**
     * 构造 Webhook 命令
     *
     * @return Webhook 命令
     */
    private GitWebhookCommand command() {
        return GitWebhookCommand.builder()
                .repoId(1L)
                .rawBody("{\"commit\":\"abc123\"}")
                .signature("signature")
                .build();
    }

    /**
     * 构造解析后的载荷
     *
     * @return Webhook 载荷
     */
    private GitWebhookDTO payload() {
        GitWebhookDTO payload = new GitWebhookDTO();
        payload.setCommitHash("abc123");
        payload.setBranch("master");
        payload.setAuthorName("author");
        payload.setAuthorEmail("author@example.com");
        payload.setCommitMessage("提交说明");
        return payload;
    }
}
