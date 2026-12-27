package com.dwl.service.code_analysis.application.handler.webhook;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.exception.code_analysis.CodeAnalysisException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.service.code_analysis.application.command.analysis.GitWebhookCommand;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import com.dwl.service.code_analysis.application.webhook.GitWebhookPayloadParser;
import com.dwl.service.code_analysis.application.webhook.WebhookSignatureVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Git Webhook 接收命令处理器
 * <p>
 * Webhook 路径负责仓库校验、签名密钥校验、HMAC 验签与载荷解析，随后交由
 * {@link GitWebhookCommitProcessor} 完成提交幂等保存与变更分析创建；本地轮询路径
 * 跳过验签直接进入同一核心编排。幂等键为 repo_id + commit_hash，对应唯一索引 uk_repo_hash
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GitWebhookCommandHandler {

    /** 协作依赖：{@link GitRepositoryInfoPort} */
    private final GitRepositoryInfoPort gitRepositoryInfoPort;
    /** 协作依赖：{@link WebhookSignatureVerifier} */
    private final WebhookSignatureVerifier signatureVerifier;
    /** 协作依赖：{@link GitWebhookPayloadParser} */
    private final GitWebhookPayloadParser payloadParser;
    /** 协作依赖：{@link GitWebhookCommitProcessor} */
    private final GitWebhookCommitProcessor gitWebhookCommitProcessor;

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
        return gitWebhookCommitProcessor.processCommit(command.getRepoId(), payload, SourceType.AUTO);
    }

    /**
     * 直接处理已验证的提交载荷（本地轮询入口）
     * <p>
     * 绕过签名校验，直接进入核心编排。适用于本地轮询、CLI 触发等可信场景，
     * 触发来源记录为定时触发，与 Webhook 自动触发共用同一分析创建与用例自动生成链路。
     *
     * @param repoId  仓库 ID
     * @param payload 已校验的提交载荷
     * @return 分析 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handlePayload(Long repoId, GitWebhookDTO payload) {
        gitRepositoryInfoPort.findRepoInfo(repoId)
                .orElseThrow(() -> CodeAnalysisException.repositoryNotFound(repoId));
        payloadParser.validateRequiredFields(payload);
        return gitWebhookCommitProcessor.processCommit(repoId, payload, SourceType.SCHEDULED);
    }
}