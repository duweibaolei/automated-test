package com.dwl.web.action;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Objects;
import java.util.Set;

/**
 * 动作请求参数绑定器
 * <p>
 * 统一完成 JSON 节点到强类型命令、查询对象的转换与 Bean Validation 校验，
 * 统一将 JSON 解析异常转换为业务错误码，避免各动作提供器重复实现转换逻辑。
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class ActionPayloadBinder {

    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link Validator} */
    private final Validator validator;

    /**
     * 将 JSON 节点转换为目标类型，不执行校验
     *
     * @param payload      请求参数节点，为空或 null 节点返回 null
     * @param type         目标类型
     * @param errorMessage 解析失败时的错误提示
     * @param <T>          目标类型
     * @return 转换后的对象，原始节点为空时返回 null
     */
    public <T> T read(JsonNode payload, Class<T> type, String errorMessage) {
        if (Objects.isNull(payload) || payload.isNull()) {
            return null;
        }
        try {
            return objectMapper.treeToValue(payload, type);
        } catch (JacksonException | IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, errorMessage, exception);
        }
    }

    /**
     * 将 JSON 节点转换为目标类型并执行 Bean Validation 校验
     *
     * @param payload      请求参数节点
     * @param type         目标类型
     * @param errorMessage 解析或空参数校验失败时的错误提示
     * @param <T>          目标类型
     * @return 转换并校验后的对象
     */
    public <T> T bind(JsonNode payload, Class<T> type, String errorMessage) {
        T value = read(payload, type, errorMessage);
        if (Objects.isNull(value)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, errorMessage);
        }
        return validate(value);
    }

    /**
     * 复制请求对象、补充指定字段后转换并校验
     *
     * @param payload      原始请求参数节点，为空时按空对象处理
     * @param fieldName    需要写入的字段名，为空时不写入
     * @param fieldValue   需要写入的字段值，为空时不写入
     * @param type         目标类型
     * @param errorMessage 解析或校验失败时的错误提示
     * @param <T>          目标类型
     * @return 转换并校验后的对象
     */
    public <T> T bindWithField(JsonNode payload, String fieldName, Object fieldValue,
                               Class<T> type, String errorMessage) {
        ObjectNode body = copyObject(payload);
        if (Objects.nonNull(fieldName) && Objects.nonNull(fieldValue)) {
            body.putPOJO(fieldName, fieldValue);
        }
        return bind(body, type, errorMessage);
    }

    /**
     * 复制 JSON 对象节点，非对象或空节点时创建空对象
     *
     * @param payload 原始请求参数节点
     * @return 可修改的对象节点副本
     */
    public ObjectNode copyObject(JsonNode payload) {
        if (Objects.isNull(payload) || payload.isNull()) {
            return objectMapper.createObjectNode();
        }
        if (!payload.isObject()) {
            return objectMapper.createObjectNode();
        }
        return payload.deepCopy().asObject();
    }

    /**
     * 对已转换对象执行 Bean Validation 校验
     *
     * @param value 待校验对象
     * @param <T>   对象类型
     * @return 原对象
     */
    public <T> T validate(T value) {
        Set<ConstraintViolation<T>> violations = validator.validate(value);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return value;
    }
}