package com.dwl.grpc.client;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * C 引擎 gRPC 客户端配置
 * <p>
 * 绑定 grpc.client.engine 前缀，地址/超时/重试/失败策略全部由配置驱动，不在代码中硬编码
 * 配置来源：classpath:config/grpc.yml 与环境变量
 *
 * @Author ByDWL
 */
@Data
@ConfigurationProperties(prefix = "grpc.client.engine")
@Schema(description = """
        C 引擎 gRPC 客户端配置
        
        绑定 grpc.client.engine 前缀，地址/超时/重试/失败策略全部由配置驱动，不在代码中硬编码。
        配置来源：classpath:config/grpc.yml 与环境变量。
        """)
public class EngineGrpcProperties {

    /**
     * 是否启用 gRPC 客户端
     * <p>
     * 关闭时装配层直接使用本地启发式实现
     */
    private boolean enabled = true;

    /**
     * 引擎服务主机
     */
    private String host = "localhost";

    /**
     * 引擎服务端口
     */
    private int port = 9090;

    /**
     * 是否启用 TLS
     */
    private boolean useTls = false;

    /**
     * CA 证书路径 (use-tls=true 时可选)
     */
    private String trustCertPath;

    /**
     * 单次调用超时时间 (毫秒)
     * <p>
     * 默认 20s: 本机实测首次建连约 13.7s、单次 ComputeDiff 约 2.9s，3s 会在冷启动时
     * 必然超时并全部降级为启发式；20s 覆盖「首次建连 + 一次 diff」并留出余量
     */
    private long deadlineMillis = 20000L;

    /**
     * 是否启用 gRPC 原生重试
     * <p>
     * 关闭后调用失败直接进入 fallback 判定，不进行额外尝试
     */
    private boolean retryEnabled = true;

    /**
     * 最大尝试次数 (含首次调用)，小于 2 时视为关闭重试
     */
    private int maxAttempts = 3;

    /**
     * 首次重试退避时间 (毫秒)
     */
    private long initialBackoffMillis = 100L;

    /**
     * 最大重试退避时间 (毫秒)
     */
    private long maxBackoffMillis = 1000L;

    /**
     * 退避倍数
     */
    private double backoffMultiplier = 2.0D;

    /**
     * 可重试的 gRPC 状态码
     * <p>
     * 默认只保留 UNAVAILABLE（连接失败等瞬时不可用）。
     * 不再默认重试 DEADLINE_EXCEEDED：客户端超时后引擎侧仍可能继续克隆与解析，
     * 重试会叠加同一仓库的克隆次数，在克隆成本收敛前表现为超时雪崩；
     * 需要时可由 {@code GRPC_ENGINE_RETRY_STATUS_CODES} 显式加回。
     */
    private List<String> retryableStatusCodes = List.of("UNAVAILABLE");

    /**
     * 引擎调用失败时是否回落到本地启发式分析
     * <p>
     * 默认 true，保证变更分析接口不会因引擎不可用而返回 500
     */
    private boolean fallbackEnabled = true;
}