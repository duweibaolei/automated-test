package com.dwl.grpc.client.engine;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 引擎分支枚举查询
 * <p>
 * gRPC 客户端对外的分支枚举请求，不暴露 protobuf 生成类型
 *
 * @param repoId         仓库 ID
 * @param repoUrl        仓库地址
 * @param credentialType 认证方式
 * @param credentialKey  认证密钥，禁止记录日志
 * @Author ByDWL
 */
@Schema(description = """
        引擎分支枚举查询
        
        gRPC 客户端对外的分支枚举请求，不暴露 protobuf 生成类型
        """)
public record EngineBranchQuery(
        long repoId,
        String repoUrl,
        String credentialType,
        String credentialKey
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
