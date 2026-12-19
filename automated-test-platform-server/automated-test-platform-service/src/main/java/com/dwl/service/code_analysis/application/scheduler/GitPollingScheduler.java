package com.dwl.service.code_analysis.application.scheduler;

import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import com.dwl.service.code_analysis.application.handler.webhook.GitWebhookCommandHandler;
import com.dwl.service.code_analysis.application.support.GitRemoteClient;
import com.dwl.service.code_analysis.config.GitPollingProperties;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Git 仓库轮询调度器
 * <p>
 * 本地演示场景无法接收 Git Webhook 时的兜底方案。
 * 定时扫描所有已启用的 Git 仓库，对比远端分支头部与本地已记录的最新提交，
 * 有变更则 fetch 新提交并触发变更分析。
 * 默认关闭，需要在配置中设置 {@code atp.git-polling.enabled=true} 启用。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "atp.git-polling", name = "enabled", havingValue = "true")
public class GitPollingScheduler {

    private final GitPollingProperties properties;
    private final GitRepositoryRepository gitRepositoryRepository;
    private final GitCommitRepository gitCommitRepository;
    private final GitWebhookCommandHandler gitWebhookCommandHandler;

    /**
     * 懒初始化的 JGit 远端客户端
     */
    private volatile GitRemoteClient remoteClient;

    /**
     * 构造函数
     *
     * @param properties               轮询配置
     * @param gitRepositoryRepository  Git 仓库配置仓储
     * @param gitCommitRepository      Git 提交仓储
     * @param gitWebhookCommandHandler 提交处理命令处理器（绕过验签入口）
     */
    public GitPollingScheduler(GitPollingProperties properties,
                               GitRepositoryRepository gitRepositoryRepository,
                               GitCommitRepository gitCommitRepository,
                               GitWebhookCommandHandler gitWebhookCommandHandler) {
        this.properties = properties;
        this.gitRepositoryRepository = gitRepositoryRepository;
        this.gitCommitRepository = gitCommitRepository;
        this.gitWebhookCommandHandler = gitWebhookCommandHandler;
    }

    /**
     * 定时扫描所有启用的 Git 仓库
     */
    @Scheduled(fixedDelayString = "${atp.git-polling.interval-ms:60000}")
    public void scan() {
        List<GitRepository> repos = gitRepositoryRepository.findAllEnabled();
        if (repos.isEmpty()) {
            log.debug("轮询调度：暂无启用的 Git 仓库，跳过");
            return;
        }

        log.info("Git 轮询开始：共 {} 个仓库，间隔 {} ms", repos.size(), properties.getIntervalMs());
        int repoChecked = 0;
        int commitProcessed = 0;

        for (GitRepository repo : repos) {
            try {
                commitProcessed += scanRepo(repo);
                repoChecked++;
            } catch (Exception e) {
                log.error("仓库轮询失败，跳过继续下一个：repoId={}，repoUrl={}",
                        repo.getId(), repo.getRepoUrl(), e);
            }
        }

        log.info("Git 轮询完成：已检查 {} / {} 个仓库，触发 {} 次提交分析",
                repoChecked, repos.size(), commitProcessed);
    }

    /**
     * 扫描单个仓库的所有分支变更
     *
     * @param repo Git 仓库配置
     * @return 本次触发的提交分析次数
     */
    private int scanRepo(GitRepository repo) throws GitAPIException, IOException {
        Map<String, String> branchHeads = getRemoteClient()
                .fetchBranchHeads(repo.getRepoUrl(), repo.getCredentialType(), repo.getCredentialKey());
        if (branchHeads.isEmpty()) {
            log.warn("仓库远端没有可追踪的分支：repoId={}，repoUrl={}", repo.getId(), repo.getRepoUrl());
            return 0;
        }

        int processed = 0;
        for (Map.Entry<String, String> entry : branchHeads.entrySet()) {
            String branch = entry.getKey();
            String remoteHead = entry.getValue();

            // 对比本地已记录的最新提交
            Optional<GitCommit> localLatest = gitCommitRepository.findLatestByRepoIdAndBranch(
                    repo.getId(), branch);
            String localHash = localLatest.map(GitCommit::getCommitHash).orElse(null);

            if (Objects.equals(localHash, remoteHead)) {
                // 无变更
                continue;
            }

            log.info("检测到分支变更：repoId={}，branch={}，local={}，remote={}",
                    repo.getId(), branch, localHash, remoteHead);

            // localHash 为 null 表示首次扫描，只处理远端 HEAD 提交，不遍历历史
            List<GitWebhookDTO> newCommits = getRemoteClient().listNewCommits(
                    repo.getRepoUrl(), repo.getCredentialType(), repo.getCredentialKey(),
                    branch, localHash, properties.getMaxCommitsPerRepo());

            for (GitWebhookDTO commit : newCommits) {
                try {
                    Long analysisId = gitWebhookCommandHandler.handlePayload(repo.getId(), commit);
                    if (Objects.nonNull(analysisId)) {
                        processed++;
                    }
                } catch (Exception e) {
                    log.error("提交处理失败：repoId={}，commitHash={}", repo.getId(), commit.getCommitHash(), e);
                }
            }
        }
        return processed;
    }

    /**
     * 获取（或懒创建）JGit 远端客户端
     *
     * @return GitRemoteClient 实例
     */
    private GitRemoteClient getRemoteClient() {
        if (Objects.isNull(remoteClient)) {
            synchronized (this) {
                if (Objects.isNull(remoteClient)) {
                    remoteClient = new GitRemoteClient(
                            properties.getWorkDir(),
                            properties.getFetchTimeoutSeconds());
                }
            }
        }
        return remoteClient;
    }
}
