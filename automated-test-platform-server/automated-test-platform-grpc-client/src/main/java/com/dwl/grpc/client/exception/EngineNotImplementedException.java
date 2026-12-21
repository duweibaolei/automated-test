package com.dwl.grpc.client.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

import java.io.Serial;
import java.util.Objects;

/**
 * 引擎能力未实现异常
 * <p>
 * 引擎返回业务码 501 时抛出，表示该 RPC 的能力尚未实现，而不是调用失败或引擎不可用。
 * 上层据此与 {@link EngineUnavailableException} 区分，决定降级原因与日志语义。
 *
 * @Author ByDWL
 */
@Schema(description = """
        引擎能力未实现异常
        
        引擎返回业务码 501 时抛出，表示该 RPC 的能力尚未实现，而不是调用失败或引擎不可用。
        上层据此与 {@link EngineUnavailableException} 区分，决定降级原因与日志语义。
        """)
@Getter
public class EngineNotImplementedException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 未实现的 RPC 名称。
     */
    private final String rpcName;

    /**
     * 引擎业务码。
     */
    private final int code;

    /**
     * 构造引擎能力未实现异常。
     *
     * @param rpcName RPC 名称
     * @param code    引擎业务码
     * @param message 引擎返回的消息
     */
    public EngineNotImplementedException(String rpcName, int code, String message) {
        super("引擎能力尚未实现：rpc=" + rpcName + "，code=" + code
                + "，message=" + (Objects.isNull(message) ? "" : message));
        this.rpcName = rpcName;
        this.code = code;
    }
}