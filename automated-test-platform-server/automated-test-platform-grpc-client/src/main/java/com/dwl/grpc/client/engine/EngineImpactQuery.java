package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 引擎影响分析查询
 * <p>
 * gRPC 客户端对外的影响分析请求，不暴露 protobuf 生成类型
 *
 * @param repoId         仓库 ID
 * @param repoUrl        仓库地址
 * @param branch         分支名
 * @param endCommit      截止 Commit Hash
 * @param credentialType 认证方式
 * @param credentialKey  认证密钥，禁止记录日志
 * @param changedFiles   变更文件明细
 * @param traceId        链路追踪标识，为空时由客户端按调用生成
 * @Author ByDWL
 */
@Schema(description = """
        引擎影响分析查询
        
        gRPC 客户端对外的影响分析请求，不暴露 protobuf 生成类型
        """)
public record EngineImpactQuery(
        long repoId,
        String repoUrl,
        String branch,
        String endCommit,
        String credentialType,
        String credentialKey,
        List<EngineChangedFile> changedFiles,
        String traceId
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 兼容不含追踪标识的构造方式
     *
     * @param repoId         仓库 ID
     * @param repoUrl        仓库地址
     * @param branch         分支名
     * @param endCommit      截止 Commit Hash
     * @param credentialType 认证方式
     * @param credentialKey  认证密钥
     * @param changedFiles   变更文件明细
     */
    public EngineImpactQuery(long repoId, String repoUrl, String branch, String endCommit,
                             String credentialType, String credentialKey,
                             List<EngineChangedFile> changedFiles) {
        this(repoId, repoUrl, branch, endCommit, credentialType, credentialKey, changedFiles, null);
    }
}
