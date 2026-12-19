package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 引擎差异查询
 * <p>
 * gRPC 客户端对外的差异请求，不暴露 protobuf 生成类型，
 * 上层模块无需依赖传输协议即可调用引擎
 *
 * @param repoId         仓库 ID
 * @param repoUrl        仓库地址
 * @param branch         分支名
 * @param startCommit    起始 Commit Hash
 * @param endCommit      截止 Commit Hash
 * @param credentialType 认证方式
 * @param credentialKey  认证密钥，禁止记录日志
 * @param traceId        链路追踪标识，为空时由客户端按调用生成
 * @Author ByDWL
 */
@Schema(description = """
        引擎差异查询
        
        gRPC 客户端对外的差异请求，不暴露 protobuf 生成类型，
        上层模块无需依赖传输协议即可调用引擎
        """)
public record EngineDiffQuery(
        long repoId,
        String repoUrl,
        String branch,
        String startCommit,
        String endCommit,
        String credentialType,
        String credentialKey,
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
     * @param startCommit    起始 Commit Hash
     * @param endCommit      截止 Commit Hash
     * @param credentialType 认证方式
     * @param credentialKey  认证密钥
     */
    public EngineDiffQuery(long repoId, String repoUrl, String branch, String startCommit,
                           String endCommit, String credentialType, String credentialKey) {
        this(repoId, repoUrl, branch, startCommit, endCommit, credentialType, credentialKey, null);
    }
}
