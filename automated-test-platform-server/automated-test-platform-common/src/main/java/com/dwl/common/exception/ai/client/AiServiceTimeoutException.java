package com.dwl.common.exception.ai.client;

import com.dwl.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;

/**
 * AI 服务调用超时异常
 * <p>
 * 连接或读取超时时抛出，错误码 5003，与「服务不可用」区分以便调用方决定重试或降级
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 服务调用超时异常
        
        连接或读取超时时抛出，错误码 5003，与「服务不可用」区分以便调用方决定重试或降级
        """)
public class AiServiceTimeoutException extends AiServiceException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 使用消息构造异常
     *
     * @param message 错误消息
     */
    public AiServiceTimeoutException(String message) {
        super(ErrorCode.AI_SERVICE_TIMEOUT, message);
    }

    /**
     * 使用消息与原因构造异常
     *
     * @param message 错误消息
     * @param cause   原因异常
     */
    public AiServiceTimeoutException(String message, Throwable cause) {
        super(ErrorCode.AI_SERVICE_TIMEOUT, message, cause);
    }
}