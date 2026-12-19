package com.dwl.ai.client;

import com.dwl.ai.client.config.AiServiceProperties;
import com.dwl.ai.client.dto.AiResponse;
import com.dwl.common.exception.ai.client.AiServiceDisabledException;
import com.dwl.common.exception.ai.client.AiServiceTimeoutException;
import com.dwl.common.exception.ai.client.AiServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;
import java.util.function.Supplier;

import static com.dwl.common.constant.ai.AiServiceConstant.SERVICE_TOKEN_HEADER;

/**
 * AI 服务调用执行器
 * <p>
 * 负责一次 AI 调用的编排：解析地址、发送 HTTP、按配置对「不可用」与「超时」退避重试，
 * 并把编解码与异常翻译委托给 {@link AiServicePayloadCodec} 与
 * 不负责业务编排，也不在失败时构造替代结果。
 *
 * @Author ByDWL
 */
@Slf4j
public class AiServiceInvoker {

    /**
     * 客户端配置
     */
    private final AiServiceProperties properties;

    /**
     * RestClient 实例
     */
    private final RestClient restClient;

    /**
     * JSON 编解码器
     */
    private final AiServicePayloadCodec payloadCodec;

    /**
     * 异常翻译器
     */
    private final AiServiceErrorTranslator errorTranslator;

    /**
     * 构造调用执行器
     *
     * @param properties   客户端配置
     * @param restClient   RestClient 实例
     * @param objectMapper JSON 序列化器
     */
    public AiServiceInvoker(AiServiceProperties properties, RestClient restClient,
                            ObjectMapper objectMapper) {
        this.properties = properties;
        this.restClient = restClient;
        this.payloadCodec = new AiServicePayloadCodec(objectMapper);
        this.errorTranslator = new AiServiceErrorTranslator();
    }

    /**
     * 发起 POST 调用
     *
     * @param operation    操作名，用于日志与异常消息
     * @param path         接口路径
     * @param requestBody  请求体
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 业务数据
     */
    public <T> T post(String operation, String path, Object requestBody,
                      ParameterizedTypeReference<AiResponse<T>> responseType) {
        return executeWithRetry(operation, () -> doPost(operation, path, requestBody, responseType));
    }

    /**
     * 发起 GET 调用
     *
     * @param operation    操作名，用于日志与异常消息
     * @param path         接口路径
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 业务数据
     */
    public <T> T get(String operation, String path,
                     ParameterizedTypeReference<AiResponse<T>> responseType) {
        return executeWithRetry(operation, () -> doGet(operation, path, responseType));
    }

    /**
     * 发起 GET 调用并返回统一响应体，不校验业务码
     * <p>
     * 供需要区分业务码的轮询类调用使用
     *
     * @param operation    操作名
     * @param path         接口路径
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 统一响应体
     */
    public <T> AiResponse<T> getEnvelope(String operation, String path,
                                         ParameterizedTypeReference<AiResponse<T>> responseType) {
        return executeWithRetry(operation, () -> doGetEnvelope(operation, path, responseType));
    }

    /**
     * 执行 POST 请求
     *
     * @param operation    操作名
     * @param path         接口路径
     * @param requestBody  请求体
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 业务数据
     */
    private <T> T doPost(String operation, String path, Object requestBody,
                         ParameterizedTypeReference<AiResponse<T>> responseType) {
        String requestJson = payloadCodec.serialize(operation, requestBody);
        String responseBody;
        try {
            RestClient.RequestBodySpec requestSpec = restClient.post()
                    .uri(resolveUrl(operation, path))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON);
            applyServiceToken(requestSpec);
            responseBody = requestSpec
                    .body(requestJson)
                    .retrieve()
                    .body(String.class);
        } catch (ResourceAccessException exception) {
            throw errorTranslator.translateTransportFailure(operation, exception);
        } catch (RestClientResponseException exception) {
            throw errorTranslator.translateHttpStatus(operation, exception);
        }
        return payloadCodec.parse(operation, responseBody, responseType);
    }

    /**
     * 执行 GET 请求
     *
     * @param operation    操作名
     * @param path         接口路径
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 业务数据
     */
    private <T> T doGet(String operation, String path,
                        ParameterizedTypeReference<AiResponse<T>> responseType) {
        return payloadCodec.parse(operation, doGetBody(operation, path), responseType);
    }

    /**
     * 执行 GET 请求并返回统一响应体
     *
     * @param operation    操作名
     * @param path         接口路径
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 统一响应体
     */
    private <T> AiResponse<T> doGetEnvelope(String operation, String path,
                                            ParameterizedTypeReference<AiResponse<T>> responseType) {
        return payloadCodec.parseEnvelope(operation, doGetBody(operation, path), responseType);
    }

    /**
     * 执行 GET 并返回原始响应文本
     *
     * @param operation 操作名
     * @param path      接口路径
     * @return 响应文本
     */
    private String doGetBody(String operation, String path) {
        try {
            RestClient.RequestHeadersSpec<?> requestSpec = restClient.get()
                    .uri(resolveUrl(operation, path))
                    .accept(MediaType.APPLICATION_JSON);
            applyServiceToken(requestSpec);
            return requestSpec
                    .retrieve()
                    .body(String.class);
        } catch (ResourceAccessException exception) {
            throw errorTranslator.translateTransportFailure(operation, exception);
        } catch (RestClientResponseException exception) {
            throw errorTranslator.translateHttpStatus(operation, exception);
        }
    }

    /**
     * 按配置注入服务间鉴权请求头
     * <p>
     * 令牌为空时不发送请求头，与 AI 服务「未配置令牌只允许回环匿名」的规则一致
     *
     * @param requestSpec 请求规格
     */
    private void applyServiceToken(RestClient.RequestHeadersSpec<?> requestSpec) {
        String token = properties.getToken();
        if (Objects.isNull(token) || token.isBlank()) {
            return;
        }
        requestSpec.header(SERVICE_TOKEN_HEADER, token.trim());
    }

    /**
     * 按配置执行重试
     * <p>
     * 仅「不可用」与「超时」重试；返回体异常与禁用状态直接抛出
     *
     * @param operation 操作名
     * @param call      单次调用
     * @param <T>       返回类型
     * @return 调用结果
     */
    private <T> T executeWithRetry(String operation, Supplier<T> call) {
        if (!properties.isEnabled()) {
            log.warn("AI 服务客户端已禁用：operation={}", operation);
            throw new AiServiceDisabledException("AI 服务调用已禁用：operation=" + operation);
        }
        int maxAttempts = properties.isRetryEnabled() ? Math.max(1, properties.getMaxAttempts()) : 1;
        long backoffMillis = Math.max(1L, properties.getInitialBackoffMillis());
        for (int attempt = 1; ; attempt++) {
            try {
                return call.get();
            } catch (AiServiceUnavailableException | AiServiceTimeoutException exception) {
                if (attempt >= maxAttempts) {
                    log.warn("AI 服务调用失败：operation={}，attempts={}，code={}，reason={}",
                            operation, attempt, exception.getCode(), exception.getMessage());
                    throw exception;
                }
                log.warn("AI 服务调用失败，准备重试：operation={}，attempt={}/{}，"
                                + "code={}，reason={}",
                        operation, attempt, maxAttempts, exception.getCode(),
                        exception.getMessage());
                sleep(operation, backoffMillis);
                backoffMillis = nextBackoff(backoffMillis);
            }
        }
    }

    /**
     * 计算下一次退避时间
     *
     * @param currentMillis 当前退避时间
     * @return 下一次退避时间
     */
    private long nextBackoff(long currentMillis) {
        double multiplier = Math.max(1.0D, properties.getBackoffMultiplier());
        long maxBackoffMillis = Math.max(currentMillis, properties.getMaxBackoffMillis());
        return Math.min(maxBackoffMillis, (long) (currentMillis * multiplier));
    }

    /**
     * 休眠指定时间
     *
     * @param operation     操作名
     * @param backoffMillis 退避时间
     */
    private void sleep(String operation, long backoffMillis) {
        try {
            Thread.sleep(backoffMillis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AiServiceUnavailableException(
                    "AI 服务调用被中断：operation=" + operation, exception);
        }
    }

    /**
     * 解析接口地址
     *
     * @param operation 操作名
     * @param path      接口路径
     * @return 完整地址
     */
    private String resolveUrl(String operation, String path) {
        String baseUrl = properties.getUrl();
        if (Objects.isNull(baseUrl) || baseUrl.isBlank()) {
            log.warn("AI 服务地址未配置：operation={}", operation);
            throw new AiServiceDisabledException("AI 服务地址未配置：operation=" + operation);
        }
        String normalized = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return normalized + path;
    }
}
