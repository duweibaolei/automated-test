package com.dwl.service.code_analysis.application.handler.webhook;

import com.dwl.common.enums.SourceType;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import com.dwl.service.code_analysis.application.command.analysis.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisCommandService;
import com.dwl.service.code_analysis.application.webhook.GitWebhookPayloadParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.util.number.NumberUtils.nullToZero;

/**
 * Git 提交变更分析编排器
 * <p>
 * 负责提交幂等判定、起始提交解析、提交记录独立事务保存与变更分析创建命令构造；
 * 提交记录并发撞唯一键时回查已有提交并复用其 ID，下游分析创建按 commitId 幂等返回同一分析
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GitWebhookCommitProcessor {

    /** 协作依赖：{@link GitCommitRepository} */
    private final GitCommitRepository gitCommitRepository;
    /** 协作依赖：{@link ChangeAnalysisRepository} */
    private final ChangeAnalysisRepository changeAnalysisRepository;
    /** 协作依赖：{@link ChangeAnalysisCommandService} */
    private final ChangeAnalysisCommandService changeAnalysisCommandService;
    /** 协作依赖：{@link GitWebhookPayloadParser} */
    private final GitWebhookPayloadParser payloadParser;
    /** 协作依赖：{@link IndependentTransactionExecutor} */
    private final IndependentTransactionExecutor independentTransactionExecutor;

    /**
     * 共用核心编排：幂等判定 -> 起始提交 -> 保存提交 -> 触发变更分析
     *
     * @param repoId        仓库 ID
     * @param payload       提交载荷
     * @param triggerSource 触发来源
     * @return 分析 ID；重复提交时返回已存在的分析 ID
     */
    public Long processCommit(Long repoId, GitWebhookDTO payload, SourceType triggerSource) {
        GitCommit existing = gitCommitRepository.findByRepoIdAndCommitHash(
                repoId, payload.getCommitHash()).orElse(null);
        if (Objects.nonNull(existing)) {
            return resolveExistingAnalysisId(repoId, payload, existing);
        }
        String startCommitHash = resolveStartCommitHash(repoId, payload);
        Long commitId = saveCommitIdempotently(repoId, payload, triggerSource);
        Long analysisId = changeAnalysisCommandService.create(
                buildAnalysisCommand(repoId, payload, startCommitHash, commitId, triggerSource));
        log.info("提交处理完成：repoId={}，commitHash={}，analysisId={}",
                repoId, payload.getCommitHash(), analysisId);
        return analysisId;
    }

    /**
     * 解析已存在提交对应的分析 ID
     *
     * @param repoId   仓库 ID
     * @param payload  提交载荷
     * @param existing 已存在的提交记录
     * @return 已有分析 ID，未创建过分析返回 null
     */
    private Long resolveExistingAnalysisId(Long repoId, GitWebhookDTO payload, GitCommit existing) {
        Long analysisId = changeAnalysisRepository
                .findAnalysisIdByCommitId(existing.getId()).orElse(null);
        log.info("重复提交，已忽略：repoId={}，commitHash={}，analysisId={}",
                repoId, payload.getCommitHash(), analysisId);
        return analysisId;
    }

    /**
     * 解析起始提交：同仓库同分支最近一次已记录的提交；首次处理时以当前提交自身为空差异基线
     *
     * @param repoId  仓库 ID
     * @param payload 提交载荷
     * @return 起始提交哈希
     */
    private String resolveStartCommitHash(Long repoId, GitWebhookDTO payload) {
        Optional<String> latestCommitHash = gitCommitRepository
                .findLatestByRepoIdAndBranch(repoId, payload.getBranch())
                .map(GitCommit::getCommitHash);
        String startCommitHash = latestCommitHash.orElse(payload.getCommitHash());
        if (latestCommitHash.isEmpty()) {
            log.info("首次处理分支，无前序提交基线，以当前提交作为空差异基线："
                            + "repoId={}，branch={}，commitHash={}",
                    repoId, payload.getBranch(), payload.getCommitHash());
        }
        return startCommitHash;
    }

    /**
     * 在独立事务中保存提交记录；并发撞唯一键时回查已有提交并复用其 ID
     *
     * @param repoId        仓库 ID
     * @param payload       提交载荷
     * @param triggerSource 触发来源
     * @return 提交记录 ID
     */
    private Long saveCommitIdempotently(Long repoId, GitWebhookDTO payload, SourceType triggerSource) {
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
                triggerSource.getCode());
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
        return commitId;
    }

    /**
     * 构造变更分析创建命令
     *
     * @param repoId          仓库 ID
     * @param payload         提交载荷
     * @param startCommitHash 起始提交哈希
     * @param commitId        提交记录 ID
     * @param triggerSource   触发来源
     * @return 创建变更分析命令
     */
    private CreateChangeAnalysisCommand buildAnalysisCommand(Long repoId, GitWebhookDTO payload,
                                                             String startCommitHash, Long commitId,
                                                             SourceType triggerSource) {
        return BeanCopyUtils.copy(payload, CreateChangeAnalysisCommand.class, (source, target) -> {
            target.setRepoId(repoId);
            target.setStartCommitHash(startCommitHash);
            target.setEndCommitHash(source.getCommitHash());
            target.setCommitId(commitId);
            target.setTriggerSource(triggerSource.getCode());
            target.setChangedFiles(nullToZero(source.getChangedFiles()));
            target.setAdditions(nullToZero(source.getAdditions()));
            target.setDeletions(nullToZero(source.getDeletions()));
        });
    }
}