package com.dwl.ai.client.config;

import com.dwl.ai.client.AiServiceClient;
import com.dwl.ai.client.HttpAiServiceClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 服务客户端自动装配
 * <p>
 * 始终注册客户端 Bean，由 ai.service.enabled 在调用时决定是否放行：
 * 关闭时调用方收到 {@link com.dwl.common.exception.ai.client.AiServiceDisabledException}，
 * 而不是让应用启动失败或静默返回伪造结果
 *
 * @Author ByDWL
 */
@Configuration
@EnableConfigurationProperties(AiServiceProperties.class)
public class AiServiceClientConfiguration {

    /**
     * 创建 AI 服务客户端
     *
     * @param properties 客户端配置
     * @return AI 服务客户端
     */
    @Bean
    public AiServiceClient aiServiceClient(AiServiceProperties properties) {
        return new HttpAiServiceClient(properties);
    }
}
