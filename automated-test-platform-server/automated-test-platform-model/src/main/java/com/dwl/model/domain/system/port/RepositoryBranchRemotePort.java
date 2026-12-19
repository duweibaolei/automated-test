package com.dwl.model.domain.system.port;


import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 仓库远端分支查询端口
 * <p>
 * 系统管理域的出站端口，由基础设施层的引擎适配器实现，
 * 领域与应用层只依赖本接口，不感知 gRPC 或 C 引擎。
 *
 * @Author ByDWL
 */
@Schema(description = """
        仓库远端分支查询端口
        
        系统管理域的出站端口，由基础设施层的引擎适配器实现，
        领域与应用层只依赖本接口，不感知 gRPC 或 C 引擎。
        """)
public interface RepositoryBranchRemotePort {

    /**
     * 枚举远端仓库分支
     *
     * @param repoId         仓库 ID
     * @param repoUrl        仓库地址
     * @param credentialType 认证方式
     * @param credentialKey  认证密钥，禁止记录日志
     * @return 远端分支列表，默认分支置首
     */
    List<RemoteBranch> listBranches(Long repoId, String repoUrl,
                                    String credentialType, String credentialKey);

    /**
     * 远端分支条目
     *
     * @param name          分支名
     * @param defaultBranch 是否为默认分支
     */
    record RemoteBranch(String name, boolean defaultBranch) {
    }

}
