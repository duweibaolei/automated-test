package com.dwl.grpc.client;

import com.dwl.grpc.client.engine.*;
import com.dwl.grpc.engine.*;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.util.text.TextUtils.nullToEmpty;

/**
 * 引擎 proto 映射
 * <p>
 * 集中承担传输无关类型与 protobuf 类型之间的双向映射，
 * 让客户端类只保留调用、校验与生命周期职责，
 * 上层模块也不会因为映射逻辑而接触 protobuf
 *
 * @Author ByDWL
 */
@Schema(description = """
        引擎 proto 映射
        
        集中承担传输无关类型与 protobuf 类型之间的双向映射，
        让客户端类只保留调用、校验与生命周期职责，
        上层模块也不会因为映射逻辑而接触 protobuf
        """)
final class EngineProtoMapper {

    private EngineProtoMapper() {
    }

    /**
     * 构建 protobuf 差异请求
     *
     * @param query 差异查询
     * @return protobuf 差异请求
     */
    static DiffRequest toDiffRequest(EngineDiffQuery query) {
        return toDiffRequest(query, query.traceId());
    }

    /**
     * 构建 protobuf 差异请求并指定链路追踪标识
     *
     * @param query   差异查询
     * @param traceId 链路追踪标识，可为空
     * @return protobuf 差异请求
     */
    static DiffRequest toDiffRequest(EngineDiffQuery query, String traceId) {
        return DiffRequest.newBuilder()
                .setRepoId(query.repoId())
                .setRepoUrl(nullToEmpty(query.repoUrl()))
                .setBranch(nullToEmpty(query.branch()))
                .setStartCommit(nullToEmpty(query.startCommit()))
                .setEndCommit(nullToEmpty(query.endCommit()))
                .setCredentialType(nullToEmpty(query.credentialType()))
                .setCredentialKey(nullToEmpty(query.credentialKey()))
                .setTraceId(nullToEmpty(traceId))
                .build();
    }

    /**
     * 构建 protobuf 影响分析请求
     *
     * @param query 影响分析查询
     * @return protobuf 影响分析请求
     */
    static ImpactRequest toImpactRequest(EngineImpactQuery query) {
        return toImpactRequest(query, query.traceId());
    }

    /**
     * 构建 protobuf 影响分析请求并指定链路追踪标识
     *
     * @param query   影响分析查询
     * @param traceId 链路追踪标识，可为空
     * @return protobuf 影响分析请求
     */
    static ImpactRequest toImpactRequest(EngineImpactQuery query, String traceId) {
        ImpactRequest.Builder builder = ImpactRequest.newBuilder()
                .setRepoId(query.repoId())
                .setRepoUrl(nullToEmpty(query.repoUrl()))
                .setBranch(nullToEmpty(query.branch()))
                .setCredentialType(nullToEmpty(query.credentialType()))
                .setCredentialKey(nullToEmpty(query.credentialKey()))
                .setEndCommit(nullToEmpty(query.endCommit()))
                .setTraceId(nullToEmpty(traceId));
        if (Objects.isNull(query.changedFiles())) {
            return builder.build();
        }
        for (EngineChangedFile changedFile : query.changedFiles()) {
            if (Objects.isNull(changedFile) || Objects.isNull(changedFile.filePath())
                    || changedFile.filePath().isBlank()) {
                continue;
            }
            builder.addChangedFiles(changedFile.filePath());
            builder.addChangedFileDetails(ChangedFile.newBuilder()
                    .setFilePath(changedFile.filePath())
                    .addAllAddedLines(nullToEmptyList(changedFile.addedLines()))
                    .addAllRemovedLines(nullToEmptyList(changedFile.removedLines()))
                    .build());
        }
        return builder.build();
    }

    /**
     * 构建 protobuf 分支枚举请求
     *
     * @param query 分支枚举查询
     * @return protobuf 分支枚举请求
     */
    static ListBranchesRequest toListBranchesRequest(EngineBranchQuery query) {
        return ListBranchesRequest.newBuilder()
                .setRepoId(query.repoId())
                .setRepoUrl(nullToEmpty(query.repoUrl()))
                .setCredentialType(nullToEmpty(query.credentialType()))
                .setCredentialKey(nullToEmpty(query.credentialKey()))
                .build();
    }

    /**
     * 映射分支枚举响应为传输无关结果
     *
     * @param response protobuf 分支枚举响应
     * @return 分支枚举结果
     */
    static EngineBranchList toBranchList(ListBranchesResponse response) {
        List<EngineBranch> branches = new ArrayList<>();
        for (BranchInfo branch : response.getBranchesList()) {
            branches.add(new EngineBranch(branch.getName(), branch.getIsDefault()));
        }
        return new EngineBranchList(List.copyOf(branches));
    }

    /**
     * 映射差异响应为传输无关结果
     *
     * @param response protobuf 差异响应
     * @return 差异结果
     */
    static EngineDiffResult toDiffResult(DiffResponse response) {
        List<EngineFileDiff> files = new ArrayList<>();
        for (FileDiff fileDiff : response.getFileDiffsList()) {
            files.add(new EngineFileDiff(
                    fileDiff.getFilePath(),
                    fileDiff.getChangeType(),
                    fileDiff.getAdditions(),
                    fileDiff.getDeletions(),
                    fileDiff.getPatch(),
                    List.copyOf(fileDiff.getAddedLinesList()),
                    List.copyOf(fileDiff.getRemovedLinesList())));
        }
        return new EngineDiffResult(response.getCode(), response.getMessage(),
                response.getPatchTruncated(), List.copyOf(files));
    }

    /**
     * 映射影响分析响应为传输无关结果
     *
     * @param response protobuf 影响分析响应
     * @return 影响分析结果
     */
    static EngineImpactResult toImpactResult(ImpactResponse response) {
        List<EngineScopeImpact> impacts = new ArrayList<>();
        for (ScopeImpact impact : response.getImpactsList()) {
            impacts.add(new EngineScopeImpact(
                    impact.getScopeType(),
                    impact.getScopeName(),
                    impact.getScopePath(),
                    List.copyOf(impact.getRelatedFilesList()),
                    impact.getImpactKind(),
                    impact.getEvidence()));
        }
        return new EngineImpactResult(response.getCode(), response.getMessage(),
                List.copyOf(impacts));
    }

    /**
     * null 列表转空列表
     *
     * @param values 原始列表
     * @return 非空列表
     */
    private static List<Integer> nullToEmptyList(List<Integer> values) {
        return Objects.isNull(values) ? List.of() : values;
    }
}
