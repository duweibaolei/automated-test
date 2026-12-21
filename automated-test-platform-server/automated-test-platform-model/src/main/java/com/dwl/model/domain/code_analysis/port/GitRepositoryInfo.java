package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 仓库配置信息快照
 * <p>
 * 代码分析域从系统管理域获取的最小仓库信息集合，只包含引擎与分析链路真正需要的字段，
 * 避免分析域直接依赖系统管理域的聚合根与仓储
 *
 * @param repoId         仓库 ID
 * @param repoUrl        仓库地址
 * @param branchDefault  默认分支
 * @param credentialType 认证方式
 * @param credentialKey  认证密钥（禁止记录日志）
 * @param webhookSecret  Webhook 签名密钥（禁止记录日志）
 * @Author ByDWL
 */
@Schema(description = """
        仓库配置信息快照
        
        代码分析域从系统管理域获取的最小仓库信息集合，只包含引擎与分析链路真正需要的字段，
        避免分析域直接依赖系统管理域的聚合根与仓储
        """)
public record GitRepositoryInfo(
        @Schema(description = "仓库 ID") Long repoId,
        @Schema(description = "仓库地址") String repoUrl,
        @Schema(description = "默认分支") String branchDefault,
        @Schema(description = "认证方式") String credentialType,
        @Schema(description = "认证密钥") String credentialKey,
        @Schema(description = "Webhook 签名密钥") String webhookSecret
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}