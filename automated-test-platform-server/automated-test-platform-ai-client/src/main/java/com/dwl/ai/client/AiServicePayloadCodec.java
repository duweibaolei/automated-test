package com.dwl.ai.client;

import com.dwl.ai.client.dto.AiResponse;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.ai.client.AiServiceResponseCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.exception.ai.client.AiServiceResponseException;
import org.springframework.core.ParameterizedTypeReference;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;

import static com.dwl.common.constant.ai.AiServiceConstant.PAYLOAD_MAX_EXCERPT_LENGTH;

/**
 * AI 服务 JSON 编解码器
 * <p>
 * 只负责请求序列化与统一响应体的解析校验：业务码必须为 200，data 不得为空，
 * 解析失败统一抛出 {@link AiServiceResponseException}；不涉及 HTTP 与重试
 *
 * @Author ByDWL
 */
public class AiServicePayloadCodec {

    /**
     * JSON 序列化器
     */
    private final ObjectMapper objectMapper;

    /**
     * 构造编解码器
     *
     * @param objectMapper JSON 序列化器
     */
    public AiServicePayloadCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 截断文本用于日志
     *
     * @param text 原始文本
     * @return 截断后的文本
     */
    public static String abbreviate(String text) {
        if (Objects.isNull(text)) {
            return "";
        }
        return text.length() <= PAYLOAD_MAX_EXCERPT_LENGTH
                ? text : text.substring(0, PAYLOAD_MAX_EXCERPT_LENGTH) + "...";
    }

    /**
     * 序列化请求体
     *
     * @param operation   操作名
     * @param requestBody 请求体
     * @return JSON 文本
     */
    public String serialize(String operation, Object requestBody) {
        try {
            return objectMapper.writeValueAsString(requestBody);
        } catch (JacksonException exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "AI 请求序列化失败：operation=" + operation, exception);
        }
    }

    /**
     * 解析并校验统一响应体
     *
     * @param operation    操作名
     * @param responseBody 响应文本
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 业务数据
     */
    public <T> T parse(String operation, String responseBody,
                       ParameterizedTypeReference<AiResponse<T>> responseType) {
        AiResponse<T> response = parseEnvelope(operation, responseBody, responseType);
        if (Objects.isNull(response.getData())) {
            if (response.getCode() != AiServiceResponseCode.SUCCESS.getValue()) {
                throw new AiServiceResponseException("AI 服务业务码异常：operation=" + operation
                        + ", code=" + response.getCode() + ", message=" + response.getMessage());
            }
            throw new AiServiceResponseException("AI 服务返回数据为空：operation=" + operation);
        }
        return response.getData();
    }

    /**
     * 解析统一响应体但不校验业务码
     * <p>
     * 供需要区分业务码（如轮询时 404 表示运行不存在）的调用方使用
     *
     * @param operation    操作名
     * @param responseBody 响应文本
     * @param responseType 响应泛型
     * @param <T>          业务数据类型
     * @return 统一响应体
     */
    public <T> AiResponse<T> parseEnvelope(String operation, String responseBody,
                                           ParameterizedTypeReference<AiResponse<T>> responseType) {
        AiResponse<T> response;
        try {
            JavaType javaType = objectMapper.getTypeFactory().constructType(responseType.getType());
            response = objectMapper.readValue(responseBody, javaType);
        } catch (JacksonException exception) {
            throw new AiServiceResponseException("AI 服务返回体无法解析：operation=" + operation
                    + ", reason=" + exception.getOriginalMessage()
                    + ", body=" + abbreviate(responseBody), exception);
        }
        if (Objects.isNull(response)) {
            throw new AiServiceResponseException("AI 服务返回体为空：operation=" + operation);
        }
        return response;
    }
}