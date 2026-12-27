package com.dwl.service.system.engine;

import com.dwl.grpc.client.EngineGrpcClient;
import com.dwl.grpc.client.engine.EngineBranch;
import com.dwl.grpc.client.engine.EngineBranchList;
import com.dwl.grpc.client.engine.EngineBranchQuery;
import com.dwl.model.domain.system.port.RepositoryBranchRemotePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 仓库远端分支 gRPC 适配器
 * <p>
 * 实现系统管理域的出站端口，调用 C 引擎 ListBranches 并把传输类型映射为域内条目；
 * 引擎异常原样上抛，由应用层转换为业务异常
 *
 * @Author ByDWL
 */
@Slf4j
@RequiredArgsConstructor
public class GrpcRepositoryBranchAdapter implements RepositoryBranchRemotePort {

    /** 协作依赖：{@link EngineGrpcClient} */
    private final EngineGrpcClient engineGrpcClient;

    /**
     * 枚举远端仓库分支
     *
     * @param repoId         仓库 ID
     * @param repoUrl        仓库地址
     * @param credentialType 认证方式
     * @param credentialKey  认证密钥，禁止记录日志
     * @return 远端分支列表，默认分支置首
     */
    @Override
    public List<RemoteBranch> listBranches(Long repoId, String repoUrl,
                                           String credentialType, String credentialKey) {
        long engineRepoId = Objects.isNull(repoId) ? 0L : repoId;
        EngineBranchList branchList = engineGrpcClient.listBranches(
                new EngineBranchQuery(engineRepoId, repoUrl, credentialType, credentialKey));

        List<RemoteBranch> branches = new ArrayList<>(branchList.branches().size());
        for (EngineBranch branch : branchList.branches()) {
            branches.add(new RemoteBranch(branch.name(), branch.defaultBranch()));
        }
        log.debug("已查询远端分支列表：repoId={}，size={}", repoId, branches.size());
        return branches;
    }
}
