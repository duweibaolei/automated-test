package com.dwl.ai.client.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 服务客户端配置
 * <p>
 * 绑定 ai.service 前缀，服务地址、超时、重试与启用开关全部由配置驱动，不在代码中硬编码
 * 配置来源：classpath:config/ai.yml 与环境变量
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "ai.service")
public class AiServiceProperties {

    /**
     * 是否启用 AI 服务调用
     * <p>
     * 关闭时调用方会收到明确的禁用异常，不会静默返回伪造结果
     */
    private boolean enabled = true;

    /**
     * AI 服务基础地址，例如 {@code http://localhost:8000}
     */
    private String url = "http://localhost:8000";

    /**
     * 服务间鉴权令牌
     * <p>
     * 与 AI 服务的 {@code SERVICE_AUTH_TOKEN} 保持一致；非空时每个请求携带
     * {@code X-ATP-Token} 请求头。AI 服务监听回环地址且未配置令牌时可为空，
     * 此时不发送请求头，与 AI 服务「未配置令牌只允许回环匿名」的规则一致
     */
    private String token = "";

    /**
     * 建立连接超时时间 (秒)
     */
    private int connectTimeout = 5;

    /**
     * 读取响应超时时间 (秒)
     */
    private int readTimeout = 60;

    /**
     * 是否启用失败重试
     * <p>
     * 仅对「服务不可用」与「调用超时」重试，业务码异常与返回体异常不重试
     */
    private boolean retryEnabled = true;

    /**
     * 最大尝试次数 (含首次调用)，小于 2 时不会发生重试
     */
    private int maxAttempts = 2;

    /**
     * 首次重试退避时间 (毫秒)
     */
    private long initialBackoffMillis = 200L;

    /**
     * 最大重试退避时间 (毫秒)
     */
    private long maxBackoffMillis = 1000L;

    /**
     * 退避倍数
     */
    private double backoffMultiplier = 2.0D;
}
