package com.dwl.grpc.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * C 引擎 gRPC 客户端自动装配
 * <p>
 * 仅在 grpc.client.engine.enabled=true (缺省 true) 时注册客户端 Bean
 * 关闭时装配层自动回落到本地启发式实现
 *
 * @Author ByDWL
 */
@Configuration
@EnableConfigurationProperties(EngineGrpcProperties.class)
public class EngineGrpcClientConfiguration {

    /**
     * 创建 C 引擎 gRPC 客户端
     *
     * @param properties 客户端配置
     * @return gRPC 客户端
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "grpc.client.engine", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public EngineGrpcClient engineGrpcClient(EngineGrpcProperties properties) {
        return new EngineGrpcClient(properties);
    }
}
