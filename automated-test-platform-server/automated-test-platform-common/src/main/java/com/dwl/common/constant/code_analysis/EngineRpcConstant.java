package com.dwl.common.constant.code_analysis;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 引擎 RPC 常量
 * <p>
 * 统一维护 C 引擎 gRPC 方法名、业务响应码与通道默认参数，跨语言契约保持不变。
 *
 * @Author ByDWL
 */
public final class EngineRpcConstant {

    /**
     * gRPC 单条消息最大接收字节数
     */
    public static final int GRPC_MAX_INBOUND_MESSAGE_SIZE = 8 * 1024 * 1024;
    /**
     * gRPC 原生重试接受的最小尝试次数
     */
    public static final int GRPC_MIN_RETRY_ATTEMPTS = 2;
    /**
     * gRPC 保活时间（秒）
     */
    public static final long GRPC_KEEPALIVE_SECONDS = 30L;
    /**
     * gRPC 保活超时（秒）
     */
    public static final long GRPC_KEEPALIVE_TIMEOUT_SECONDS = 10L;
    /**
     * gRPC 关闭通道等待秒数
     */
    public static final long GRPC_SHUTDOWN_TIMEOUT_SECONDS = 3L;

    private EngineRpcConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}