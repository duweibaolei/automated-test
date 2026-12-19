package com.dwl.service.code_analysis.config;

import com.dwl.grpc.client.EngineGrpcClient;
import com.dwl.grpc.client.EngineGrpcProperties;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.service.code_analysis.application.port.EngineAnalysisPort;
import com.dwl.service.code_analysis.infrastructure.engine.GrpcEngineAnalysisAdapter;
import com.dwl.service.code_analysis.infrastructure.engine.HeuristicEngineAnalysisAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

/**
 * 引擎分析端口装配
 * <p>
 * 按 grpc.client.engine 配置切换实现：
 * enabled=true 时使用 gRPC 实现 (引擎失败按 fallback-enabled 决定是否回落)，
 * enabled=false 时直接使用本地启发式实现
 * 应用层只注入一个 EngineAnalysisPort，不感知具体实现
 *
 * @Author ByDWL
 */
@Slf4j
@Configuration
public class EngineAnalysisPortConfiguration {

    /**
     * 注册本地启发式分析实现
     * <p>
     * 不由组件扫描注册，避免与 gRPC 实现同时成为候选 Bean
     *
     * @return 启发式分析实现
     */
    @Bean
    public HeuristicEngineAnalysisAdapter heuristicEngineAnalysisAdapter() {
        return new HeuristicEngineAnalysisAdapter();
    }

    /**
     * 注册引擎分析端口
     *
     * @param heuristicEngineAnalysisAdapter 本地启发式实现
     * @param engineGrpcClientProvider       gRPC 客户端 (未启用时为空)
     * @param gitRepositoryInfoPort          Git 仓库信息端口
     * @param engineGrpcProperties           gRPC 客户端配置
     * @return 引擎分析端口实现
     */
    @Bean
    public EngineAnalysisPort engineAnalysisPort(
            HeuristicEngineAnalysisAdapter heuristicEngineAnalysisAdapter,
            ObjectProvider<EngineGrpcClient> engineGrpcClientProvider,
            GitRepositoryInfoPort gitRepositoryInfoPort,
            EngineGrpcProperties engineGrpcProperties) {
        EngineGrpcClient engineGrpcClient = engineGrpcClientProvider.getIfAvailable();
        if (Objects.isNull(engineGrpcClient)) {
            log.info("引擎 gRPC 客户端已禁用，使用启发式分析端口");
            return heuristicEngineAnalysisAdapter;
        }
        log.info("引擎 gRPC 客户端已启用，使用 gRPC 分析端口：fallbackEnabled={}",
                engineGrpcProperties.isFallbackEnabled());
        return new GrpcEngineAnalysisAdapter(engineGrpcClient, heuristicEngineAnalysisAdapter,
                gitRepositoryInfoPort, engineGrpcProperties.isFallbackEnabled());
    }
}
