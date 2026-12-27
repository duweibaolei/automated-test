package com.dwl.service.code_analysis.infrastructure.engine;

import com.dwl.common.enums.code_analysis.engine.EngineRpcMethod;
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
import com.dwl.service.code_analysis.infrastructure.engine.scope.EngineScopeMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.*;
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
            return degradeToHeuristic(request, exception, ENGINE_UNIMPLEMENTED_REASON,
                    ENGINE_UNIMPLEMENTED_SUMMARY_SUFFIX);
        } catch (EngineCallFailedException exception) {
            // 业务码失败必须终止分析，不因 fallback-enabled 降级为空 diff 假成功
            log.error("引擎差异计算失败，终止分析：repoId={}，code={}，message={}",
                    request.getRepoId(), exception.getCode(), exception.getMessage());
            throw new EngineAnalysisFailedException(EngineRpcMethod.COMPUTE_DIFF.getCode(), exception.getCode(),
                    exception.getMessage());
        } catch (EngineUnavailableException exception) {
            return degradeToHeuristic(request, exception, ENGINE_CALL_FAILED_REASON,
                    ENGINE_DEGRADED_SUMMARY_SUFFIX);
        }
        return analyzeWithDiff(request, repoId, repoUrl, credentialType, credentialKey, diffResult);
    }

    /**
     * 基于差异结果继续执行影响分析，失败时按配置降级并附带补丁信息
     *
     * @param request        分析请求
     * @param repoId         仓库 ID
     * @param repoUrl        仓库地址
     * @param credentialType 凭证类型
     * @param credentialKey  凭证密钥
     * @param diffResult     引擎差异结果
     * @return 分析结果
     */
    private EngineAnalysisResult analyzeWithDiff(EngineAnalysisRequest request, long repoId, String repoUrl,
                                                 String credentialType, String credentialKey,
                                                 EngineDiffResult diffResult) {
        List<EngineFileDiff> fileDiffs = diffResult.files();
        List<String> changedFilePaths = EngineAnalysisResultSupport.changedFilePaths(fileDiffs);
        EngineAnalysisRequest mergedRequest = EngineAnalysisResultSupport.mergeScale(request, fileDiffs);
        // 补丁先于影响分析组装，影响分析失败时仍随降级结果返回
        String diffPatch = EngineAnalysisResultSupport.buildDiffPatch(fileDiffs);
        boolean diffPatchTruncated = diffResult.patchTruncated();
        log.info("引擎差异计算完成：repoId={}，branch={}，diffCode={}，diffs={}，patchBytes={}",
                request.getRepoId(), request.getBranch(), diffResult.code(), fileDiffs.size(),
                diffPatch.length());
        // 空差异（如根提交空基线）跳过影响分析，避免向引擎传入空变更文件列表触发业务错误
        if (fileDiffs.isEmpty()) {
            log.info("引擎差异为空，跳过影响分析：repoId={}，branch={}，endCommit={}",
                    request.getRepoId(), request.getBranch(), request.getEndCommitHash());
            return EngineAnalysisResultSupport.withDiffPatch(
                    EngineAnalysisResultSupport.buildAnalysisResult(mergedRequest, changedFilePaths, List.of()),
                    diffPatch, diffPatchTruncated);
        }
        // 2. 影响分析失败时基于已合并 diff 规模的启发式结果降级，不回到原始请求
        try {
            EngineAnalysisResult result = analyzeImpactWithEngine(repoId, repoUrl, credentialType,
                    credentialKey, mergedRequest, fileDiffs);
            return EngineAnalysisResultSupport.withDiffPatch(result, diffPatch, diffPatchTruncated);
        } catch (EngineNotImplementedException exception) {
            return EngineAnalysisResultSupport.withDiffPatch(
                    degradeToHeuristic(mergedRequest, exception, ENGINE_UNIMPLEMENTED_REASON,
                            ENGINE_UNIMPLEMENTED_SUMMARY_SUFFIX, changedFilePaths),
                    diffPatch, diffPatchTruncated);
        } catch (EngineCallFailedException | EngineUnavailableException exception) {
            return EngineAnalysisResultSupport.withDiffPatch(
                    degradeToHeuristic(mergedRequest, exception, ENGINE_CALL_FAILED_REASON,
                            ENGINE_DEGRADED_SUMMARY_SUFFIX, changedFilePaths),
                    diffPatch, diffPatchTruncated);
        }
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
        List<String> changedFilePaths = EngineAnalysisResultSupport.changedFilePaths(fileDiffs);
        EngineImpactResult impactResult = engineGrpcClient.analyzeImpact(new EngineImpactQuery(
                repoId, repoUrl, nullToEmpty(mergedRequest.getBranch()),
                nullToEmpty(mergedRequest.getEndCommitHash()), credentialType, credentialKey,
                EngineAnalysisResultSupport.toChangedFiles(fileDiffs)));
        List<EngineAnalysisResult.AffectedScopeDraft> engineScopes =
                EngineScopeMapper.map(impactResult, fileDiffs);
        EngineAnalysisResult result = EngineAnalysisResultSupport.buildAnalysisResult(mergedRequest,
                changedFilePaths, engineScopes.isEmpty()
                        ? ScopeKeywordResolver.resolve(mergedRequest.getCommitMessages())
                        : engineScopes);
        log.info("引擎分析完成：repoId={}，branch={}，diffFiles={}，impacts={}",
                mergedRequest.getRepoId(), mergedRequest.getBranch(),
                changedFilePaths.size(), engineScopes.size());
        return result;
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
}