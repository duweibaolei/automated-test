package com.dwl.grpc.client.exception;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;

/**
 * 引擎不可用异常
 * <p>
 * gRPC 调用失败（连接失败 / 超时 / 非 OK 状态）时抛出，
 * 上层据此决定降级到本地启发式实现还是向上传递。
 *
 * @Author ByDWL
 */
@Schema(description = """
        引擎不可用异常
        
        
        gRPC 调用失败（连接失败 / 超时 / 非 OK 状态）时抛出，
        上层据此决定降级到本地启发式实现还是向上传递。
        """)
public class EngineUnavailableException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 构造引擎不可用异常。
     *
     * @param message 异常消息
     * @param cause   原始异常
     */
    public EngineUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * 是否由调用超时引起。
     * <p>全局异常处理器据此把超时映射为 5003，其余不可用映射为 5001。</p>
     *
     * @return 超时返回 true
     */
    public boolean isTimeout() {
        return getCause() instanceof StatusRuntimeException statusException
                && statusException.getStatus().getCode() == Status.Code.DEADLINE_EXCEEDED;
    }
}