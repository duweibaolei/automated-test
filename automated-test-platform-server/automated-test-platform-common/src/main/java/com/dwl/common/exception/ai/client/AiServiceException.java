package com.dwl.common.exception.ai.client;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;

/**
 * AI 服务调用异常基类
 * <p>
 * 继承 BusinessException，由全局异常处理器统一转换为 R 响应，避免 AI 故障穿透成 HTTP 500，
 * 子类按失败类型区分，调用方可据此决定是否降级。
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 服务调用异常基类
        
        继承 BusinessException，由全局异常处理器统一转换为 R 响应，避免 AI 故障穿透成 HTTP 500，
        类按失败类型区分，调用方可据此决定是否降级。
        """)
public class AiServiceException extends BusinessException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 使用错误码与消息构造异常
     *
     * @param errorCode 错误码
     * @param message   错误消息
     */
    public AiServiceException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    /**
     * 使用错误码、消息与原因构造异常
     *
     * @param errorCode 错误码
     * @param message   错误消息
     * @param cause     原因异常
     */
    public AiServiceException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}