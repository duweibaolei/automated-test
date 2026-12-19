package com.dwl.service.code_analysis.application.handler.webhook;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.exception.code_analysis.CodeAnalysisException;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import com.dwl.service.code_analysis.application.command.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.command.GitWebhookCommand;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisApplicationService;
import com.dwl.service.code_analysis.application.webhook.GitWebhookPayloadParser;
import com.dwl.service.code_analysis.application.webhook.WebhookSignatureVerifier;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static com.dwl.common.util.number.NumberUtils.nullToZero;

/**
 * Git Webhook 接收命令处理器
 * <p>
 * 应用层写操作处理器，负责 Webhook 用例编排：
 * 仓库校验 -> 签名密钥校验 -> 验签 -> 载荷解析 -> 幂等判定 -> 解析起始提交 -> 保存提交 -> 触发变更分析
 * 签名计算、载荷解析与字段校验分别由验签器和解析器承担。
 * <p>
 * 核心编排逻辑（幂等判定至触发分析）抽成 {@link #processCommit} 独立方法，
 * 供 Webhook 路径与本地轮询路径共用。幂等键为 repo_id + commit_hash，
 * 对应唯一索引 uk_repo_hash，重复推送不会重复分析。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Git Webhook 接收命令处理器
        
        应用层写操作处理器，负责 Webhook 用例编排：仓库校验 -> 签名密钥校验 -> 验签 -> 载荷解析 -> 幂等判定 -> 解析起始提交 -> 保存提交 -> 触发变更分析签名计算、载荷解析与字段校验分别由验签器和解析器承担。核心编排逻辑（幂等判定至触发分析）抽成独立方法，供 Webhook 路径与本地轮询路径共用。幂等键为 repo_id + commit_hash，对应唯一索引 uk_repo_hash，重复推送不会重复分析。
        """)
public class GitWebhookCommandHandler {

    private final GitRepositoryInfoPort gitRepositoryInfoPort;
    private final GitCommitRepository gitCommitRepository;
    private final ChangeAnalysisRepository changeAnalysisRepository;
    private final ChangeAnalysisApplicationService changeAnalysisApplicationService;
    private final WebhookSignatureVerifier signatureVerifier;
    private final GitWebhookPayloadParser payloadParser;

    /**
     * 独立事务执行器，用于提交记录保存的冲突恢复
     */
    private final IndependentTransactionExecutor independentTransactionExecutor;

    /**
     * 处理 Git Webhook 推送
     * <p>
     * Webhook 专属入口：先验签与解析，再走共用的核心编排。
     *
     * @param command Webhook 接收命令
     * @return 分析 ID；重复推送时返回已存在的分析 ID，找不到则为 null
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(GitWebhookCommand command) {
        // 1. 仓库校验（共用）
        gitRepositoryInfoPort.findRepoInfo(command.getRepoId())
                .orElseThrow(() -> CodeAnalysisException.repositoryNotFound(command.getRepoId()));

        // 2. 签名密钥校验（Webhook 专属）
        GitRepositoryInfo repository = gitRepositoryInfoPort.findRepoInfo(command.getRepoId()).orElseThrow();
        String secret = repository.webhookSecret();
        if (!StringUtils.isNotNull(secret)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未配置 Webhook 签名密钥");
        }

        // 3. HMAC 验签（Webhook 专属），必须在解析请求体之前完成
        if (!signatureVerifier.verify(command.getRawBody(), secret, command.getSignature())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Webhook 签名校验失败");
        }

        // 4. 解析并校验请求体（Webhook 专属）
        GitWebhookDTO payload = payloadParser.parse(command.getRawBody());
        payloadParser.validateRequiredFields(payload);

        // 5-8. 共用核心编排
        return processCommit(command.getRepoId(), payload);
    }

    /**
     * 直接处理已验证的提交载荷（本地轮询入口）
     * <p>
     * 绕过签名校验，直接进入核心编排。适用于本地轮询、CLI 触发等可信场景。
     *
     * @param repoId  仓库 ID
     * @param payload 已校验的提交载荷
     * @return 分析 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handlePayload(Long repoId, GitWebhookDTO payload) {
        // 仓库校验（共用）
        gitRepositoryInfoPort.findRepoInfo(repoId)
                .orElseThrow(() -> CodeAnalysisException.repositoryNotFound(repoId));

        payloadParser.validateRequiredFields(payload);
        return processCommit(repoId, payload);
    }

    /**
     * 共用核心编排：幂等判定 -> 起始提交 -> 保存提交 -> 触发变更分析
     * <p>
     * 提交记录保存在独立事务中执行：并发推送撞 uk_repo_hash 唯一键时，
     * 冲突只回滚内层保存，不把外层事务标记为 rollback-only；
     * 冲突后回查已有提交并沿用其 ID，下游分析创建按 commitId 幂等返回同一分析
     *
     * @param repoId  仓库 ID
     * @param payload 提交载荷
     * @return 分析 ID；重复提交时返回已存在的分析 ID
     */
    private Long processCommit(Long repoId, GitWebhookDTO payload) {
        // 幂等判定：重复推送直接返回已有分析 ID
        Optional<GitCommit> existing = gitCommitRepository.findByRepoIdAndCommitHash(
                repoId, payload.getCommitHash());
        if (existing.isPresent()) {
            Long analysisId = changeAnalysisRepository
                    .findAnalysisIdByCommitId(existing.get().getId()).orElse(null);
            log.info("重复提交，已忽略：repoId={}，commitHash={}，analysisId={}",
                    repoId, payload.getCommitHash(), analysisId);
            return analysisId;
        }

        /* 解析起始提交：同一仓库同一分支上最近一次已记录的提交，供引擎 ComputeDiff 使用
         * 首次推送没有可用的前一条提交时保持为空，由引擎
         * 业务码与降级策略如实反映。 */
        String startCommitHash = gitCommitRepository
                .findLatestByRepoIdAndBranch(repoId, payload.getBranch())
                .map(GitCommit::getCommitHash)
                .orElse(null);
        if (!StringUtils.isNotNull(startCommitHash)) {
            log.warn("没有可用于差异基线的上一提交，起始提交保持为空："
                            + "repoId={}，branch={}，commitHash={}",
                    repoId, payload.getBranch(), payload.getCommitHash());
        }

        // 在独立事务中保存提交记录；并发推送撞唯一键时回查已有提交并复用其 ID
        GitCommit commit = GitCommit.create(
                repoId,
                payload.getCommitHash(),
                payload.getBranch(),
                payload.getAuthorName(),
                payload.getAuthorEmail(),
                payload.getCommitMessage(),
                payloadParser.parseCommitTime(payload.getCommitTime()),
                nullToZero(payload.getAdditions()),
                nullToZero(payload.getDeletions()),
                nullToZero(payload.getChangedFiles()),
                SourceType.AUTO.getCode());
        Long commitId = independentTransactionExecutor.execute(() -> {
            try {
                gitCommitRepository.save(commit);
                return commit.getId();
            } catch (DuplicateKeyException e) {
                GitCommit concurrent = gitCommitRepository.findByRepoIdAndCommitHash(
                                repoId, payload.getCommitHash())
                        .orElseThrow(() -> e);
                log.info("并发提交命中唯一键，按幂等返回已有提交：repoId={}，commitHash={}，commitId={}",
                        repoId, payload.getCommitHash(), concurrent.getId());
                return concurrent.getId();
            }
        });
        commit.setId(commitId);

        // 触发变更分析用例并关联提交；并发方已按同一 commitId 创建分析时，create 幂等返回同一分析 ID
        CreateChangeAnalysisCommand analysisCommand = BeanCopyUtils.copy(payload,
                CreateChangeAnalysisCommand.class, (source, target) -> {
                    target.setRepoId(repoId);
                    target.setStartCommitHash(startCommitHash);
                    target.setEndCommitHash(source.getCommitHash());
                    target.setCommitId(commit.getId());
                    target.setTriggerSource(SourceType.AUTO.getCode());
                    target.setChangedFiles(nullToZero(source.getChangedFiles()));
                    target.setAdditions(nullToZero(source.getAdditions()));
                    target.setDeletions(nullToZero(source.getDeletions()));
                });
        Long analysisId = changeAnalysisApplicationService.create(analysisCommand);

        log.info("提交处理完成：repoId={}，commitHash={}，analysisId={}",
                repoId, payload.getCommitHash(), analysisId);
        return analysisId;
    }
}
