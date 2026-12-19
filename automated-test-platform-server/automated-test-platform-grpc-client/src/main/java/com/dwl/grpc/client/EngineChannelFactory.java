package com.dwl.grpc.client;

import com.dwl.grpc.engine.CodeAnalysisServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.netty.shaded.io.grpc.netty.GrpcSslContexts;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.netty.shaded.io.netty.handler.ssl.SslContext;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 引擎 gRPC 通道工厂
 * <p>
 * 负责通道构建、TLS 上下文与原生重试策略，与客户端 RPC 调用职责分离。
 * 重试参数非法或未开启时保持默认行为，失败仍由上层 fallback 处理。
 *
 * @Author ByDWL
 */
@Slf4j
final class EngineChannelFactory {

    /**
     * 单条消息最大接收字节数
     */
    private static final int MAX_INBOUND_MESSAGE_SIZE = 8 * 1024 * 1024;

    /**
     * gRPC 原生重试接受的最小尝试次数
     */
    private static final int MIN_RETRY_ATTEMPTS = 2;

    /**
     * 保活时间 (秒)
     */
    private static final long KEEPALIVE_SECONDS = 30L;

    /**
     * 保活超时 (秒)
     */
    private static final long KEEPALIVE_TIMEOUT_SECONDS = 10L;

    private EngineChannelFactory() {
    }

    /**
     * 构建通道
     * <p>
     * 创建通道时不会建立实际连接，首次调用才建连
     *
     * @param properties 客户端配置
     * @return 管理通道
     */
    static ManagedChannel buildChannel(EngineGrpcProperties properties) {
        NettyChannelBuilder builder = NettyChannelBuilder
                .forAddress(properties.getHost(), properties.getPort())
                .maxInboundMessageSize(MAX_INBOUND_MESSAGE_SIZE)
                .keepAliveTime(KEEPALIVE_SECONDS, TimeUnit.SECONDS)
                .keepAliveTimeout(KEEPALIVE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .keepAliveWithoutCalls(false);
        applyRetryPolicy(builder, properties);
        if (properties.isUseTls()) {
            builder.sslContext(buildSslContext(properties.getTrustCertPath()));
        } else {
            builder.usePlaintext();
        }
        return builder.build();
    }

    /**
     * 应用 gRPC 原生重试策略
     * <p>
     * 通过 enableRetry + defaultServiceConfig 为整个引擎服务配置重试策略
     *
     * @param builder    通道构建器
     * @param properties 客户端配置
     */
    private static void applyRetryPolicy(NettyChannelBuilder builder,
                                         EngineGrpcProperties properties) {
        Map<String, Object> serviceConfig = buildServiceConfig(properties);
        if (Objects.isNull(serviceConfig)) {
            log.info("引擎 gRPC 重试未启用：enabled={}，maxAttempts={}，retryableStatusCodes={}",
                    properties.isRetryEnabled(), properties.getMaxAttempts(),
                    properties.getRetryableStatusCodes());
            return;
        }
        builder.enableRetry()
                .disableServiceConfigLookUp()
                .defaultServiceConfig(serviceConfig);
        log.info("引擎 gRPC 重试已启用：maxAttempts={}，retryableStatusCodes={}，"
                        + "initialBackoff={}ms，maxBackoff={}ms，backoffMultiplier={}",
                properties.getMaxAttempts(),
                normalizeRetryableStatusCodes(properties.getRetryableStatusCodes()),
                Math.max(1L, properties.getInitialBackoffMillis()),
                Math.max(Math.max(1L, properties.getInitialBackoffMillis()),
                        properties.getMaxBackoffMillis()),
                properties.getBackoffMultiplier());
    }

    /**
     * 构建 gRPC 服务配置
     * <p>
     * 重试关闭、尝试次数不足或没有可重试状态码时返回 {@code null}，调用方保持默认行为
     *
     * @param properties 客户端配置
     * @return 服务配置，未启用重试时为 {@code null}
     */
    static Map<String, Object> buildServiceConfig(EngineGrpcProperties properties) {
        List<String> retryableStatusCodes =
                normalizeRetryableStatusCodes(properties.getRetryableStatusCodes());
        if (!properties.isRetryEnabled()
                || properties.getMaxAttempts() < MIN_RETRY_ATTEMPTS
                || retryableStatusCodes.isEmpty()) {
            return null;
        }

        long initialBackoffMillis = Math.max(1L, properties.getInitialBackoffMillis());
        long maxBackoffMillis = Math.max(initialBackoffMillis, properties.getMaxBackoffMillis());
        Map<String, Object> retryPolicy = new HashMap<>();
        // gRPC 直接接收预解析 Map 时要求数值为 Double(与 JSON 解析结果一致), Integer 会被拒绝
        retryPolicy.put("maxAttempts", (double) properties.getMaxAttempts());
        retryPolicy.put("initialBackoff", toDurationLiteral(initialBackoffMillis));
        retryPolicy.put("maxBackoff", toDurationLiteral(maxBackoffMillis));
        retryPolicy.put("backoffMultiplier", Math.max(1.0D, properties.getBackoffMultiplier()));
        retryPolicy.put("retryableStatusCodes", retryableStatusCodes);

        Map<String, Object> methodConfig = new HashMap<>();
        methodConfig.put("name", List.of(Map.of("service",
                CodeAnalysisServiceGrpc.SERVICE_NAME)));
        methodConfig.put("retryPolicy", retryPolicy);
        return Map.of("methodConfig", List.of(methodConfig));
    }

    /**
     * 规整可重试状态码，过滤空值与无法识别的编码
     *
     * @param configured 配置的状态码列表
     * @return 规整后的状态码列表
     */
    private static List<String> normalizeRetryableStatusCodes(List<String> configured) {
        if (Objects.isNull(configured) || configured.isEmpty()) {
            return List.of();
        }
        List<String> statusCodes = new ArrayList<>();
        for (String code : configured) {
            if (Objects.isNull(code) || code.isBlank()) {
                continue;
            }
            String normalized = code.trim().toUpperCase(Locale.ROOT);
            try {
                Status.Code.valueOf(normalized);
                statusCodes.add(normalized);
            } catch (IllegalArgumentException exception) {
                log.warn("忽略未知的 gRPC 可重试状态码：{}", code);
            }
        }
        return statusCodes;
    }

    /**
     * 将毫秒转换为 gRPC 服务配置要求的秒字面量
     *
     * @param millis 毫秒
     * @return 秒字面量，如 0.100s
     */
    private static String toDurationLiteral(long millis) {
        return String.format(Locale.ROOT, "%.3fs", millis / 1000.0D);
    }

    /**
     * 构建 TLS 上下文
     *
     * @param trustCertPath CA 证书路径，为空时使用系统默认信任库
     * @return SSL 上下文
     */
    private static SslContext buildSslContext(String trustCertPath) {
        try {
            if (Objects.isNull(trustCertPath) || trustCertPath.isBlank()) {
                return GrpcSslContexts.forClient().build();
            }
            return GrpcSslContexts.forClient()
                    .trustManager(new File(trustCertPath))
                    .build();
        } catch (Exception exception) {
            throw new IllegalStateException("构建 gRPC TLS 上下文失败", exception);
        }
    }
}
