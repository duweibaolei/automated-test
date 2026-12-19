package com.dwl.service.system.config;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.grpc.client.EngineGrpcClient;
import com.dwl.model.domain.system.port.RepositoryBranchRemotePort;
import com.dwl.service.system.engine.GrpcRepositoryBranchAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

/**
 * 仓库分支远端端口装配
 * <p>
 * grpc.client.engine 启用时使用 gRPC 适配器；未启用时注册明确失败的实现，
 * 避免分支同步在无引擎环境下静默返回空列表
 *
 * @Author ByDWL
 */
@Slf4j
@Configuration
public class RepositoryBranchPortConfiguration {

    /**
     * 注册仓库分支远端端口
     *
     * @param engineGrpcClientProvider gRPC 客户端 (未启用时为空)
     * @return 仓库分支远端端口实现
     */
    @Bean
    public RepositoryBranchRemotePort repositoryBranchRemotePort(
            ObjectProvider<EngineGrpcClient> engineGrpcClientProvider) {
        EngineGrpcClient engineGrpcClient = engineGrpcClientProvider.getIfAvailable();
        if (Objects.isNull(engineGrpcClient)) {
            log.info("Engine gRPC 客户端未启用，分支同步不可用");
            return (repoId, repoUrl, credentialType, credentialKey) -> {
                throw new BusinessException(ErrorCode.GIT_REPOSITORY_BRANCH_SYNC_FAILED,
                        "C 引擎未启用，无法同步仓库分支");
            };
        }
        log.info("Engine gRPC 客户端已启用，使用 gRPC 仓库分支端口");
        return new GrpcRepositoryBranchAdapter(engineGrpcClient);
    }
}
