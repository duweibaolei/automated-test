package com.dwl.grpc.client.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

import java.io.Serial;
import java.util.Objects;

/**
 * 引擎业务失败异常
 * <p>
 * 引擎返回非 200 且非 501 的业务码时抛出（如凭证失败 401、仓库不可达 502），
 * 与传输层失败的 {@link EngineUnavailableException} 和未实现的 {@link EngineNotImplementedException} 区分。
 *
 * @Author ByDWL
 */
@Schema(description = """
        引擎业务失败异常
        
        引擎返回非 200 且非 501 的业务码时抛出（如凭证失败 401、仓库不可达 502），
        与传输层失败的 {@link EngineUnavailableException} 和未实现的 {@link EngineNotImplementedException} 区分。
        """)
@Getter
public class EngineCallFailedException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 失败的 RPC 名称。
     */
    private final String rpcName;

    /**
     * 引擎业务码。
     */
    private final int code;

    /**
     * 构造引擎业务失败异常。
     *
     * @param rpcName RPC 名称
     * @param code    引擎业务码
     * @param message 引擎返回的消息
     */
    public EngineCallFailedException(String rpcName, int code, String message) {
        super("引擎调用失败：rpc=" + rpcName + "，code=" + code
                + "，message=" + (Objects.isNull(message) ? "" : message));
        this.rpcName = rpcName;
        this.code = code;
    }
}