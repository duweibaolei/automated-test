package com.dwl.common.exception.ai.client;

import com.dwl.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 服务调用已禁用异常
 * <p>
 * ai.service.enabled=false 或服务地址未配置时抛出，错误码 5002，
 * 与「服务不可用」使用同一错误码，但类型与消息不同，调用方与日志可以区分配置关闭和网络故障。
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 服务调用已禁用异常
        
        ai.service.enabled=false 或服务地址未配置时抛出，错误码 5002，
        与「服务不可用」使用同一错误码，但类型与消息不同，调用方与日志可以区分配置关闭和网络故障。
        """)
public class AiServiceDisabledException extends AiServiceException {

    /**
     * 使用消息构造异常
     *
     * @param message 错误消息
     */
    public AiServiceDisabledException(String message) {
        super(ErrorCode.AI_SERVICE_UNAVAILABLE, message);
    }
}