package com.dwl.service.code_analysis.infrastructure.engine;

import com.dwl.common.enums.code_analysis.CodeAnalysisScopeType;
import com.dwl.common.enums.code_analysis.FileChangeType;
import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.grpc.client.EngineGrpcClient;
import com.dwl.grpc.client.engine.*;
import com.dwl.grpc.client.exception.EngineCallFailedException;
import com.dwl.grpc.client.exception.EngineNotImplementedException;
import com.dwl.grpc.client.exception.EngineUnavailableException;
import com.dwl.model.domain.code_analysis.policy.RiskAssessmentPolicy;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.service.code_analysis.application.exception.EngineAnalysisFailedException;
import com.dwl.service.code_analysis.application.port.EngineAnalysisPort;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisRequest;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.IMPACT_KIND_CHANGED_FILE;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.IMPACT_KIND_UNKNOWN;
import static com.dwl.common.constant.code_analysis.EngineRpcConstant.COMPUTE_DIFF;
import static com.dwl.common.util.text.TextUtils.nullToEmpty;

/**
 * gRPC 引擎分析实现
 * <p>
 * 通过 C 引擎 gRPC 客户端获取真实差异与影响范围：
 * ComputeDiff 取文件级差异，AnalyzeImpact 取影响范围
 * 客户端只暴露与传输无关的查询/结果类型，本实现不感知 protobuf，
 * 应用层也不会因引擎接入而编译期耦合传输协议
 * 仓库地址与认证方式/密钥从 Git 仓库配置透传给引擎，凭证只在调用参数中传递，不记录日志
 * 风险等级/摘要/测试建议由 {@link RiskAssessmentPolicy} 按变更规模推导，
 * 影响范围优先取引擎结果，为空时由 {@link ScopeKeywordResolver} 按提交信息推导
 * 引擎调用失败且允许回落时，整体降级为本地启发式分析并记录告警日志
 * 引擎未实现影响分析（业务码 501）与调用失败（传输失败或其它非 200 业务码）分开处理：
 * 两者都不作为空影响范围继续落库；fallback-enabled 开启时降级为本地启发式并写入对应降级摘要，
 * 关闭时把原始异常显式抛出
 * ComputeDiff 返回非 200 业务码时一律判定分析失败并抛出 EngineAnalysisFailedException，
 * 不受 fallback-enabled 影响；只有传输不可达与 501 才允许降级
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        gRPC 引擎分析实现
        
        通过 C 引擎 gRPC 客户端获取真实差异与影响范围：ComputeDiff 取文件级差异，AnalyzeImpact 取影响范围客户端只暴露与传输无关的查询/结果类型，本实现不感知 protobuf，应用层也不会因引擎接入而编译期耦合传输协议仓库地址与认证方式/密钥从 Git 仓库配置透传给引擎，凭证只在调用参数中传递，不记录日志风险等级/摘要/测试建议由 RiskAssessmentPolicy 按变更规模推导，影响范围优先取引擎结果，为空时由 ScopeKeywordResolver 按提交信息推导引擎调用失败且允许回落时，整体降级为本地启发式分析并记录告警日志引擎未实现影响分析（业务码 501）与调用失败（传输失败或其它非 200 业务码）分开处理：两者都不作为空影响范围继续落库；fallback-enabled 开启时降级为本地启发式并写入对应降级摘要，关闭时把原始异常显式抛出ComputeDiff 返回非 200 业务码时一律判定分析失败并抛出 EngineAnalysisFailedException，不受 fallback-enabled 影响；只有传输不可达与 501 才允许降级
        """)
public class GrpcEngineAnalysisAdapter implements EngineAnalysisPort {

    /**
     * 引擎调用失败的降级摘要后缀
     *
     */
    private static final String DEGRADED_SUMMARY_SUFFIX =
            " [引擎调用失败，已降级为本地启发式分析]";

    /**
     * 引擎未实现影响分析的降级摘要后缀
     *
     */
    private static final String UNIMPLEMENTED_SUMMARY_SUFFIX =
            " [引擎未实现影响分析，已降级为本地启发式分析]";

    /**
     * 引擎未实现影响分析的日志原因
     *
     */
    private static final String UNIMPLEMENTED_REASON = "引擎未实现影响分析";

    /**
     * 引擎调用失败的日志原因
     *
     */
    private static final String CALL_FAILED_REASON = "引擎调用失败";

    /**
     * C 引擎 gRPC 客户端
     *
     */
    private final EngineGrpcClient engineGrpcClient;

    /**
     * 本地启发式回落实现
     *
     */
    private final EngineAnalysisPort fallbackAnalysisPort;

    /**
     * Git 仓库信息端口，用于补全引擎需要的仓库地址
     *
     */
    private final GitRepositoryInfoPort gitRepositoryInfoPort;

    /**
     * 引擎失败时是否回落
     *
     */
    private final boolean fallbackEnabled;

    /**
     * 构造 gRPC 引擎分析实现
     *
     * @param engineGrpcClient      C 引擎 gRPC 客户端
     * @param fallbackAnalysisPort  本地启发式回落实现
     * @param gitRepositoryInfoPort Git 仓库信息端口
     * @param fallbackEnabled       引擎失败时是否回落
     */
    public GrpcEngineAnalysisAdapter(EngineGrpcClient engineGrpcClient,
                                     EngineAnalysisPort fallbackAnalysisPort,
                                     GitRepositoryInfoPort gitRepositoryInfoPort,
                                     boolean fallbackEnabled) {
        this.engineGrpcClient = engineGrpcClient;
        this.fallbackAnalysisPort = fallbackAnalysisPort;
        this.gitRepositoryInfoPort = gitRepositoryInfoPort;
        this.fallbackEnabled = fallbackEnabled;
    }

    /**
     * 执行引擎分析
     * <p>
     * 区分「引擎未实现影响分析」与「引擎调用失败」:
     * fallback-enabled 开启时分别降级为本地启发式并写入对应摘要；
     * 关闭时把原始异常显式抛出，不把空影响范围当成功落库
     *
     * @param request 分析请求
     * @return 分析结果
     */
    @Override
    public EngineAnalysisResult analyze(EngineAnalysisRequest request) {
        long repoId = Objects.isNull(request.getRepoId()) ? 0L : request.getRepoId();
        GitRepositoryInfo repository = resolveRepository(request.getRepoId());
        String repoUrl = Objects.isNull(repository) ? "" : nullToEmpty(repository.repoUrl());
        String credentialType = Objects.isNull(repository) ? "" : nullToEmpty(repository.credentialType());
        String credentialKey = Objects.isNull(repository) ? "" : nullToEmpty(repository.credentialKey());

        // 1. 先取差异并立即合并规模，保证后续影响分析失败时已有 diff 不丢失
        EngineDiffResult diffResult;
        try {
            diffResult = engineGrpcClient.computeDiff(new EngineDiffQuery(repoId, repoUrl,
                    nullToEmpty(request.getBranch()), nullToEmpty(request.getStartCommitHash()),
                    nullToEmpty(request.getEndCommitHash()), credentialType, credentialKey));
        } catch (EngineNotImplementedException exception) {
            return degradeToHeuristic(request, exception, UNIMPLEMENTED_REASON,
                    UNIMPLEMENTED_SUMMARY_SUFFIX);
        } catch (EngineCallFailedException exception) {
            // 业务码失败必须终止分析，不因 fallback-enabled 降级为空 diff 假成功
            log.error("引擎差异计算失败，终止分析：repoId={}，code={}，message={}",
                    request.getRepoId(), exception.getCode(), exception.getMessage());
            throw new EngineAnalysisFailedException(COMPUTE_DIFF, exception.getCode(),
                    exception.getMessage());
        } catch (EngineUnavailableException exception) {
            return degradeToHeuristic(request, exception, CALL_FAILED_REASON,
                    DEGRADED_SUMMARY_SUFFIX);
        }

        List<EngineFileDiff> fileDiffs = diffResult.files();
        List<String> changedFilePaths = fileDiffs.stream()
                .map(EngineFileDiff::filePath)
                .filter(path -> !path.isBlank())
                .toList();
        EngineAnalysisRequest mergedRequest = mergeScale(request, fileDiffs);

        // 补丁先于影响分析组装，影响分析失败时仍随降级结果返回
        String diffPatch = buildDiffPatch(fileDiffs);
        boolean diffPatchTruncated = diffResult.patchTruncated();
        log.info("引擎差异计算完成：repoId={}，branch={}，diffCode={}，diffs={}，patchBytes={}",
                request.getRepoId(), request.getBranch(), diffResult.code(), fileDiffs.size(),
                diffPatch.length());

        // 2. 影响分析失败时基于已合并 diff 规模的启发式结果降级，不回到原始请求
        try {
            EngineAnalysisResult result = analyzeImpactWithEngine(repoId, repoUrl, credentialType,
                    credentialKey, mergedRequest, fileDiffs);
            return withDiffPatch(result, diffPatch, diffPatchTruncated);
        } catch (EngineNotImplementedException exception) {
            return withDiffPatch(
                    degradeToHeuristic(mergedRequest, exception, UNIMPLEMENTED_REASON,
                            UNIMPLEMENTED_SUMMARY_SUFFIX, changedFilePaths),
                    diffPatch, diffPatchTruncated);
        } catch (EngineCallFailedException | EngineUnavailableException exception) {
            return withDiffPatch(
                    degradeToHeuristic(mergedRequest, exception, CALL_FAILED_REASON,
                            DEGRADED_SUMMARY_SUFFIX, changedFilePaths),
                    diffPatch, diffPatchTruncated);
        }
    }

    /**
     * 把补丁文本与截断标记写入分析结果
     *
     * @param result             分析结果
     * @param diffPatch          补丁文本
     * @param diffPatchTruncated 是否截断
     * @return 分析结果
     */
    private EngineAnalysisResult withDiffPatch(EngineAnalysisResult result, String diffPatch,
                                               boolean diffPatchTruncated) {
        result.setDiffPatch(diffPatch);
        result.setDiffPatchTruncated(diffPatchTruncated);
        return result;
    }

    /**
     * 按文件拼接补丁文本
     * <p>
     * 引擎返回的片段只有 @@ 头与增删行，这里补上 diff/---/+++ 文件头便于阅读与后续脱敏；
     * 空补丁（二进制或超限整文件丢弃）不参与拼接
     *
     * @param fileDiffs 引擎文件差异
     * @return 合并后的补丁文本，无内容时为空串
     */
    private String buildDiffPatch(List<EngineFileDiff> fileDiffs) {
        StringBuilder builder = new StringBuilder();
        for (EngineFileDiff fileDiff : fileDiffs) {
            String patch = fileDiff.patch();
            String path = fileDiff.filePath();
            if (Objects.isNull(patch) || patch.isEmpty() || Objects.isNull(path) || path.isBlank()) {
                continue;
            }
            builder.append("diff --git a/").append(path).append(" b/").append(path).append('\n');
            builder.append("--- a/").append(path).append('\n');
            builder.append("+++ b/").append(path).append('\n');
            builder.append(patch);
            if (patch.charAt(patch.length() - 1) != '\n') {
                builder.append('\n');
            }
        }
        return builder.toString();
    }

    /**
     * 按 fallback-enabled 降级或显式抛出
     *
     * @param request       分析请求
     * @param exception     原始异常
     * @param reason        日志原因
     * @param summarySuffix 降级摘要后缀
     * @return 分析结果
     */
    private EngineAnalysisResult degradeToHeuristic(EngineAnalysisRequest request,
                                                    RuntimeException exception,
                                                    String reason,
                                                    String summarySuffix) {
        return degradeToHeuristic(request, exception, reason, summarySuffix, List.of());
    }

    /**
     * 按 fallback-enabled 降级或显式抛出，并回填已取得的 diff 文件路径
     *
     * @param request          分析请求，已包含合并后的 diff 规模
     * @param exception        原始异常
     * @param reason           日志原因
     * @param summarySuffix    降级摘要后缀
     * @param changedFilePaths 引擎返回的变更文件路径
     * @return 分析结果
     */
    private EngineAnalysisResult degradeToHeuristic(EngineAnalysisRequest request,
                                                    RuntimeException exception,
                                                    String reason,
                                                    String summarySuffix,
                                                    List<String> changedFilePaths) {
        if (!fallbackEnabled) {
            log.error("{}，降级已禁用：repoId={}，branch={}，reason={}",
                    reason, request.getRepoId(), request.getBranch(), exception.getMessage());
            throw exception;
        }
        log.warn("{}，降级为启发式分析：repoId={}，branch={}，reason={}",
                reason, request.getRepoId(), request.getBranch(), exception.getMessage());
        EngineAnalysisResult result = fallbackAnalysisPort.analyze(request);
        result.setSummary(result.getSummary() + summarySuffix);
        result.setChangedFilePaths(changedFilePaths);
        result.setChangedFiles(request.getChangedFiles());
        result.setAdditions(request.getAdditions());
        result.setDeletions(request.getDeletions());
        return result;
    }

    /**
     * 调用 C 引擎完成影响分析并组装结果
     *
     * @param repoId         仓库 ID
     * @param repoUrl        仓库地址
     * @param credentialType 认证方式
     * @param credentialKey  认证密钥，仅在调用参数中传递，不记录日志
     * @param mergedRequest  已合并 diff 规模的分析请求
     * @param fileDiffs      引擎返回的文件差异
     * @return 分析结果
     */
    private EngineAnalysisResult analyzeImpactWithEngine(long repoId, String repoUrl,
                                                         String credentialType, String credentialKey,
                                                         EngineAnalysisRequest mergedRequest,
                                                         List<EngineFileDiff> fileDiffs) {
        List<String> changedFilePaths = fileDiffs.stream()
                .map(EngineFileDiff::filePath)
                .filter(path -> !path.isBlank())
                .toList();
        EngineImpactResult impactResult = engineGrpcClient.analyzeImpact(new EngineImpactQuery(
                repoId, repoUrl, nullToEmpty(mergedRequest.getBranch()),
                nullToEmpty(mergedRequest.getEndCommitHash()), credentialType, credentialKey,
                toChangedFiles(fileDiffs)));
        List<EngineAnalysisResult.AffectedScopeDraft> engineScopes =
                mapScopes(impactResult, changeTypeByPath(fileDiffs));

        // 风险等级/摘要/测试建议统一由共享策略推导，不回头调用降级实现补算
        RiskLevel riskLevel = RiskAssessmentPolicy.assess(mergedRequest.getChangedFiles(),
                mergedRequest.getAdditions(), mergedRequest.getDeletions());
        EngineAnalysisResult result = EngineAnalysisResult.builder()
                .riskLevel(riskLevel.getCode())
                .summary(RiskAssessmentPolicy.summary(mergedRequest.getChangedFiles(),
                        mergedRequest.getAdditions(), mergedRequest.getDeletions()))
                .testSuggestion(RiskAssessmentPolicy.suggestion(riskLevel))
                .changedFilePaths(changedFilePaths)
                .changedFiles(mergedRequest.getChangedFiles())
                .additions(mergedRequest.getAdditions())
                .deletions(mergedRequest.getDeletions())
                .affectedScopes(engineScopes.isEmpty()
                        ? ScopeKeywordResolver.resolve(mergedRequest.getCommitMessages())
                        : engineScopes)
                .build();

        log.info("引擎分析完成：repoId={}，branch={}，diffFiles={}，impacts={}",
                mergedRequest.getRepoId(), mergedRequest.getBranch(),
                changedFilePaths.size(), engineScopes.size());
        return result;
    }

    /**
     * 转换变更文件明细为引擎查询入参
     *
     * @param fileDiffs 引擎文件差异
     * @return 变更文件明细
     */
    private List<EngineChangedFile> toChangedFiles(List<EngineFileDiff> fileDiffs) {
        List<EngineChangedFile> changedFiles = new ArrayList<>();
        for (EngineFileDiff fileDiff : fileDiffs) {
            if (fileDiff.filePath().isBlank()) {
                continue;
            }
            changedFiles.add(new EngineChangedFile(fileDiff.filePath(),
                    fileDiff.addedLines(), fileDiff.removedLines()));
        }
        return changedFiles;
    }

    /**
     * 构建变更文件路径到变更类型的映射
     *
     * @param fileDiffs 引擎文件差异
     * @return 路径到归一化变更类型的映射
     */
    private Map<String, String> changeTypeByPath(List<EngineFileDiff> fileDiffs) {
        Map<String, String> changeTypeByPath = new HashMap<>();
        for (EngineFileDiff fileDiff : fileDiffs) {
            if (fileDiff.filePath().isBlank()) {
                continue;
            }
            changeTypeByPath.put(fileDiff.filePath(), FileChangeType.normalize(fileDiff.changeType()));
        }
        return changeTypeByPath;
    }

    /**
     * 将引擎影响范围映射为应用层草稿
     *
     * @param impactResult     引擎影响分析结果
     * @param changeTypeByPath 变更文件路径到变更类型的映射
     * @return 影响范围草稿列表
     */
    private List<EngineAnalysisResult.AffectedScopeDraft> mapScopes(
            EngineImpactResult impactResult, Map<String, String> changeTypeByPath) {
        List<EngineAnalysisResult.AffectedScopeDraft> scopes = new ArrayList<>();
        for (EngineScopeImpact impact : impactResult.impacts()) {
            String scopeType = impact.scopeType();
            if (scopeType.isBlank()) {
                continue;
            }
            String impactKind = impact.impactKind().isBlank()
                    ? IMPACT_KIND_UNKNOWN : impact.impactKind();
            scopes.add(EngineAnalysisResult.AffectedScopeDraft.builder()
                    .scopeType(scopeType)
                    .scopeName(impact.scopeName().isBlank()
                            ? resolveScopeName(scopeType) : impact.scopeName())
                    .scopePath(impact.scopePath())
                    .relatedFiles(impact.relatedFiles())
                    // 旧引擎不返回影响类型时归一为 unknown, 下游据此保留但不算真实范围
                    .impactKind(impactKind)
                    .evidence(impact.evidence().isBlank() ? null : impact.evidence())
                    // 只有变更文件能拿到文件级变更类型，依赖方一律 unknown
                    .changeType(IMPACT_KIND_CHANGED_FILE.equals(impactKind)
                            ? changeTypeByPath.getOrDefault(impact.scopePath(),
                            FileChangeType.UNKNOWN.getCode())
                            : FileChangeType.UNKNOWN.getCode())
                    .build());
        }
        return scopes;
    }

    /**
     * 合并引擎差异统计到分析请求
     * <p>
     * 引擎未返回差异时沿用调用方提供的统计
     *
     * @param request   原分析请求
     * @param fileDiffs 引擎文件差异列表
     * @return 合并后的分析请求
     */
    private EngineAnalysisRequest mergeScale(EngineAnalysisRequest request,
                                             List<EngineFileDiff> fileDiffs) {
        if (fileDiffs.isEmpty()) {
            return request;
        }
        int additions = fileDiffs.stream().mapToInt(EngineFileDiff::additions).sum();
        int deletions = fileDiffs.stream().mapToInt(EngineFileDiff::deletions).sum();
        return BeanCopyUtils.copy(request, EngineAnalysisRequest.class, (source, target) -> {
            target.setChangedFiles(fileDiffs.size());
            target.setAdditions(additions);
            target.setDeletions(deletions);
        });
    }

    /**
     * 解析仓库配置
     *
     * @param repoId 仓库 ID
     * @return 仓库信息，不存在时返回 null
     */
    private GitRepositoryInfo resolveRepository(Long repoId) {
        if (Objects.isNull(repoId)) {
            return null;
        }
        return gitRepositoryInfoPort.findRepoInfo(repoId).orElse(null);
    }

    /**
     * 解析影响范围默认名称
     *
     * @param scopeType 范围类型编码
     * @return 范围名称
     */
    private String resolveScopeName(String scopeType) {
        CodeAnalysisScopeType type = CodeAnalysisScopeType.fromCode(scopeType);
        return Objects.isNull(type) ? scopeType : type.getDescription();
    }
}