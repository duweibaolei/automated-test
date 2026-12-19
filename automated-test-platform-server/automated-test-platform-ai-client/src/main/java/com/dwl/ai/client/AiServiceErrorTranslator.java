package com.dwl.ai.client;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.ai.client.AiServiceException;
import com.dwl.common.exception.ai.client.AiServiceResponseException;
import com.dwl.common.exception.ai.client.AiServiceTimeoutException;
import com.dwl.common.exception.ai.client.AiServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Objects;

/**
 * AI 服务异常翻译器
 * <p>
 * 把传输层与 HTTP 状态失败翻译成调用方可以区分的异常：超时、不可用、返回体异常，
 * 并记录不含敏感信息的告警日志
 *
 * @Author ByDWL
 */
@Slf4j
public class AiServiceErrorTranslator {

    /**
     * 翻译传输层失败
     *
     * @param operation 操作名
     * @param exception 原始异常
     * @return 可区分的 AI 服务异常
     */
    public AiServiceException translateTransportFailure(String operation,
                                                        ResourceAccessException exception) {
        if (hasCause(exception, SocketTimeoutException.class)
                || hasCause(exception, HttpTimeoutException.class)) {
            log.warn("AI 服务调用超时：operation={}，reason={}",
                    operation, exception.getMessage());
            return new AiServiceTimeoutException("AI 服务调用超时：operation=" + operation
                    + ", reason=" + exception.getMessage(), exception);
        }
        log.warn("AI 服务不可用：operation={}，reason={}",
                operation, exception.getMessage());
        return new AiServiceUnavailableException("AI 服务不可用：operation=" + operation
                + ", reason=" + exception.getMessage(), exception);
    }

    /**
     * 翻译 HTTP 状态失败
     * <p>
     * 5xx 视为服务不可用并允许重试，4xx 视为请求被拒绝且不重试
     *
     * @param operation 操作名
     * @param exception 原始异常
     * @return 可区分的 AI 服务异常
     */
    public AiServiceException translateHttpStatus(String operation,
                                                  RestClientResponseException exception) {
        int status = exception.getStatusCode().value();
        String body = AiServicePayloadCodec.abbreviate(exception.getResponseBodyAsString());
        if (status >= ErrorCode.INTERNAL_ERROR.getCode()) {
            log.warn("AI 服务返回服务端错误：operation={}，status={}，body={}",
                    operation, status, body);
            return new AiServiceUnavailableException("AI 服务返回 " + status
                    + ": operation=" + operation + ", body=" + body, exception);
        }
        log.warn("AI 服务拒绝请求：operation={}，status={}，body={}",
                operation, status, body);
        return new AiServiceResponseException("AI 服务拒绝请求(" + status + "): operation="
                + operation + ", body=" + body, exception);
    }

    /**
     * 判断异常链中是否包含指定类型
     *
     * @param throwable 原始异常
     * @param type      目标类型
     * @return 是否包含
     */
    private boolean hasCause(Throwable throwable, Class<? extends Throwable> type) {
        Throwable current = throwable;
        while (Objects.nonNull(current)) {
            if (type.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
