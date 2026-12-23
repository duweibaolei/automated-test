package com.dwl.service.code_analysis.application.scheduler;

import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import com.dwl.service.code_analysis.application.handler.webhook.GitWebhookCommandHandler;
import com.dwl.service.code_analysis.application.support.GitRemoteClient;
import com.dwl.service.code_analysis.config.GitPollingProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Git 轮询调度器测试
 * <p>
 * 覆盖定时触发入口的分支扫描、首次与增量基线对比、无变更跳过及仓库异常隔离
 *
 * @Author ByDWL
 */
class GitPollingSchedulerTest {

    private final GitRepositoryInfoPort gitRepositoryInfoPort = mock(GitRepositoryInfoPort.class);
    private final GitCommitRepository gitCommitRepository = mock(GitCommitRepository.class);
    private final GitWebhookCommandHandler gitWebhookCommandHandler = mock(GitWebhookCommandHandler.class);
    private final GitRemoteClient remoteClient = mock(GitRemoteClient.class);

    private GitPollingProperties properties;

    @BeforeEach
    void setUp() {
        properties = new GitPollingProperties();
        properties.setEnabled(true);
        properties.setWorkDir("./target/git-polling-test");
        properties.setFetchTimeoutSeconds(5);
        properties.setMaxCommitsPerRepo(10);
    }

    /**
     * 检测到分支远端提交变化时逐条交给统一处理器，未变化分支直接跳过
     */
    @Test
    @DisplayName("定时扫描触发新提交并跳过未变化分支")
    void shouldTriggerHandlerForChangedBranchOnly() throws Exception {
        GitRepositoryInfo repo = repo(1L);
        when(gitRepositoryInfoPort.findEnabledRepoInfos()).thenReturn(List.of(repo));
        when(remoteClient.fetchBranchHeads(repo.repoUrl(), repo.credentialType(), repo.credentialKey()))
                .thenReturn(Map.of("master", "remote-new", "feature", "remote-same"));
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master"))
                .thenReturn(Optional.of(commit("local-old")));
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "feature"))
                .thenReturn(Optional.of(commit("remote-same")));

        GitWebhookDTO first = payload("commit-1", "master");
        GitWebhookDTO second = payload("commit-2", "master");
        when(remoteClient.listNewCommits(repo.repoUrl(), repo.credentialType(), repo.credentialKey(),
                "master", "local-old", 10)).thenReturn(List.of(first, second));
        when(gitWebhookCommandHandler.handlePayload(eq(1L), any())).thenReturn(1001L, 1002L);

        scheduler().scan();

        verify(gitWebhookCommandHandler).handlePayload(1L, first);
        verify(gitWebhookCommandHandler).handlePayload(1L, second);
        verify(remoteClient, never()).listNewCommits(anyString(), anyString(), anyString(),
                eq("feature"), anyString(), anyInt());
    }

    /**
     * 首次扫描没有本地基线时仍处理远端提交，向提交查询传入空基线，
     * 由统一处理器以首条提交自身建立空差异基线
     */
    @Test
    @DisplayName("首次扫描以空查询基线拉取远端提交")
    void shouldProcessFirstScanWithoutLocalBaseline() throws Exception {
        GitRepositoryInfo repo = repo(1L);
        when(gitRepositoryInfoPort.findEnabledRepoInfos()).thenReturn(List.of(repo));
        when(remoteClient.fetchBranchHeads(anyString(), any(), any()))
                .thenReturn(Map.of("master", "remote-head"));
        when(gitCommitRepository.findLatestByRepoIdAndBranch(1L, "master"))
                .thenReturn(Optional.empty());
        GitWebhookDTO payload = payload("commit-1", "master");
        when(remoteClient.listNewCommits(repo.repoUrl(), repo.credentialType(), repo.credentialKey(),
                "master", null, 10)).thenReturn(List.of(payload));
        when(gitWebhookCommandHandler.handlePayload(1L, payload)).thenReturn(2001L);

        scheduler().scan();

        verify(gitWebhookCommandHandler).handlePayload(1L, payload);
    }

    /**
     * 单个仓库拉取失败时不影响后续仓库继续处理
     */
    @Test
    @DisplayName("仓库异常隔离并继续处理后续仓库")
    void shouldIsolateRepoFailureAndContinueNextRepo() throws Exception {
        GitRepositoryInfo broken = repo(1L);
        GitRepositoryInfo healthy = repo(2L);
        when(gitRepositoryInfoPort.findEnabledRepoInfos()).thenReturn(List.of(broken, healthy));
        when(remoteClient.fetchBranchHeads(broken.repoUrl(), broken.credentialType(), broken.credentialKey()))
                .thenThrow(new RuntimeException("远端不可达"));
        when(remoteClient.fetchBranchHeads(healthy.repoUrl(), healthy.credentialType(), healthy.credentialKey()))
                .thenReturn(Map.of("master", "remote-head"));
        when(gitCommitRepository.findLatestByRepoIdAndBranch(2L, "master"))
                .thenReturn(Optional.empty());
        GitWebhookDTO payload = payload("commit-2", "master");
        when(remoteClient.listNewCommits(healthy.repoUrl(), healthy.credentialType(),
                healthy.credentialKey(), "master", null, 10)).thenReturn(List.of(payload));
        when(gitWebhookCommandHandler.handlePayload(2L, payload)).thenReturn(3001L);

        scheduler().scan();

        verify(gitWebhookCommandHandler).handlePayload(2L, payload);
        verify(gitWebhookCommandHandler, never()).handlePayload(eq(1L), any());
    }

    /**
     * 没有启用仓库时直接跳过，不访问远端
     */
    @Test
    @DisplayName("无启用仓库时不访问远端")
    void shouldSkipWhenNoEnabledRepos() throws Exception {
        when(gitRepositoryInfoPort.findEnabledRepoInfos()).thenReturn(List.of());

        scheduler().scan();

        verifyNoInteractions(remoteClient, gitWebhookCommandHandler);
    }

    /**
     * 构造测试用轮询调度器，注入 mock 远端客户端
     *
     * @return 轮询调度器
     */
    private GitPollingScheduler scheduler() {
        return new GitPollingScheduler(properties, gitRepositoryInfoPort,
                gitCommitRepository, gitWebhookCommandHandler) {
            @Override
            protected GitRemoteClient createRemoteClient() {
                return remoteClient;
            }
        };
    }

    /**
     * 构造仓库信息
     *
     * @param repoId 仓库 ID
     * @return 仓库信息
     */
    private GitRepositoryInfo repo(Long repoId) {
        return new GitRepositoryInfo(repoId, "https://example.com/repo" + repoId + ".git",
                "master", "none", "", null);
    }

    /**
     * 构造已有提交
     *
     * @param commitHash 提交哈希
     * @return 提交聚合
     */
    private com.dwl.model.domain.code_analysis.aggregate.GitCommit commit(String commitHash) {
        com.dwl.model.domain.code_analysis.aggregate.GitCommit commit =
                com.dwl.model.domain.code_analysis.aggregate.GitCommit.create(
                        1L, commitHash, "master", "author", "author@example.com",
                        "提交说明", LocalDateTime.now(), 1, 1, 1, "scheduled");
        commit.setId(700L);
        return commit;
    }

    /**
     * 构造远端提交载荷
     *
     * @param commitHash 提交哈希
     * @param branch     分支
     * @return Webhook 载荷
     */
    private GitWebhookDTO payload(String commitHash, String branch) {
        GitWebhookDTO payload = new GitWebhookDTO();
        payload.setCommitHash(commitHash);
        payload.setBranch(branch);
        payload.setAuthorName("author");
        payload.setAuthorEmail("author@example.com");
        payload.setCommitMessage("提交说明");
        payload.setCommitTime("2026-12-22 10:00:00");
        return payload;
    }
}
