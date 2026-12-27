package com.dwl.web.action;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.core.MethodParameter;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 接口动作分发器
 * <p>
 * 负责动作参数绑定、校验和反射调用；权限、审计与业务事务由动作方法及其应用服务处理。
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class ApiActionDispatcher {

    /**
     * 简单参数类型转换服务
     */
    private static final ConversionService CONVERSION_SERVICE = DefaultConversionService.getSharedInstance();
    /** 协作依赖：{@link ApiActionRegistry} */
    private final ApiActionRegistry actionRegistry;
    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link Validator} */
    private final Validator validator;

    /**
     * 执行指定业务动作
     * <p>
     * 统一调度入口按动作编码定位所属业务模块的动作定义，模块信息由注册表维护
     *
     * @param action  动作编码
     * @param context 调用上下文
     * @param open    是否来自开放协议入口
     * @return 动作执行结果
     */
    public Object dispatch(String action, ApiActionContext context, boolean open) {
        ActionDefinition definition = actionRegistry.find(action);
        if (definition.open() != open) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "动作不允许通过当前入口调用");
        }
        Object[] arguments = bindArguments(definition, context);
        validateArguments(definition, arguments);
        try {
            return definition.method().invoke(definition.target(), arguments);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("接口动作方法不可访问：" + definition.method(), exception);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "接口动作执行失败", cause);
        }
    }

    /**
     * 绑定方法参数
     *
     * @param definition 动作定义
     * @param context    调用上下文
     * @return 方法参数数组
     */
    private Object[] bindArguments(ActionDefinition definition, ApiActionContext context) {
        List<ActionParameter> parameters = definition.parameters();
        if (parameters.size() == 1 && parameters.getFirst().source() == ActionParameter.Source.BODY
                && !parameters.getFirst().parameter().isAnnotationPresent(RequestBody.class)
                && !String.class.equals(parameters.getFirst().parameter().getType())
                && !MultipartFile.class.isAssignableFrom(parameters.getFirst().parameter().getType())) {
            if (Objects.isNull(context.payload()) || context.payload().isNull()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "动作参数不能为空");
            }
            return new Object[]{readBody(context.payload(), parameters.getFirst().parameter().getType())};
        }
        Object[] arguments = new Object[parameters.size()];
        Set<String> queryNames = parameters.stream()
                .filter(item -> item.source() == ActionParameter.Source.PATH
                        || item.source() == ActionParameter.Source.QUERY)
                .map(ActionParameter::name)
                .collect(Collectors.toSet());
        for (int i = 0; i < parameters.size(); i++) {
            arguments[i] = bindArgument(parameters.get(i), context, queryNames);
        }
        return arguments;
    }

    /**
     * 绑定单个参数
     *
     * @param parameter 参数定义
     * @param context   调用上下文
     * @return 参数值
     */
    private Object bindArgument(ActionParameter parameter, ApiActionContext context, Set<String> queryNames) {
        Class<?> type = parameter.parameter().getType();
        return switch (parameter.source()) {
            case BODY -> bindBody(parameter, context, queryNames);
            case PATH, QUERY -> bindText(parameter, context.query().get(parameter.name()), type);
            case HEADER -> bindText(parameter, firstHeader(context.headers(), parameter.name()), type);
            case FILE -> requireFile(parameter, context);
            case SECURITY_CONTEXT -> SecurityContextHolder
                    .getContext().getAuthentication();
        };
    }

    /**
     * 绑定请求体；原始字符串直接返回，其余类型由 Jackson 转换
     *
     * @param parameter 参数定义
     * @param context   调用上下文
     * @return 请求体对象
     */
    private Object bindBody(ActionParameter parameter, ApiActionContext context, Set<String> queryNames) {
        if (String.class.equals(parameter.parameter().getType())) {
            return context.rawBody();
        }
        JsonNode payload = context.payload();
        if (Objects.isNull(payload) || payload.isNull()) {
            if (parameter.required()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "请求体不能为空：" + parameter.name());
            }
            return null;
        }
        if (!queryNames.isEmpty() && payload.isObject()) {
            ObjectNode body = payload.deepCopy().asObject();
            queryNames.forEach(body::remove);
            return readBody(body, parameter.parameter().getType());
        }
        return readBody(payload, parameter.parameter().getType());
    }

    /**
     * 将 JSON 节点转换为指定类型
     *
     * @param payload JSON 节点
     * @param type    目标类型
     * @return 转换结果
     */
    private Object readBody(JsonNode payload, Class<?> type) {
        if (Objects.isNull(payload) || payload.isNull()) {
            return null;
        }
        try {
            return objectMapper.treeToValue(payload, type);
        } catch (JacksonException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "动作参数格式错误", exception);
        }
    }

    /**
     * 绑定文本、默认值及简单类型转换
     *
     * @param parameter 参数定义
     * @param value     原始文本
     * @param type      目标类型
     * @return 转换结果
     */
    private Object bindText(ActionParameter parameter, String value, Class<?> type) {
        String actual = value;
        if ((Objects.isNull(actual) || actual.isBlank()) && Objects.nonNull(parameter.defaultValue())) {
            actual = parameter.defaultValue();
        }
        if (Objects.nonNull(actual) && actual.isBlank() && !String.class.equals(type)) {
            actual = null;
        }
        if (Objects.isNull(actual)) {
            if (parameter.required()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少必填参数：" + parameter.name());
            }
            return null;
        }
        if (String.class.equals(type)) {
            return actual;
        }
        if (Integer.class.equals(type) || int.class.equals(type)) {
            return Integer.valueOf(actual);
        }
        if (Long.class.equals(type) || long.class.equals(type)) {
            return Long.valueOf(actual);
        }
        if (Boolean.class.equals(type) || boolean.class.equals(type)) {
            return Boolean.valueOf(actual);
        }
        MethodParameter methodParameter = MethodParameter.forParameter(parameter.parameter());
        if (CONVERSION_SERVICE.canConvert(String.class, methodParameter.getParameterType())) {
            return CONVERSION_SERVICE.convert(actual, methodParameter.getParameterType());
        }
        return new BeanWrapperImpl(type).convertForProperty(actual, parameter.name());
    }

    /**
     * 获取首个请求头值，HTTP 头名称不区分大小写
     *
     * @param headers 请求头
     * @param name    头名称
     * @return 请求头值
     */
    private String firstHeader(HttpHeaders headers, String name) {
        return headers.getFirst(name);
    }

    /**
     * 获取上传文件
     *
     * @param parameter 参数定义
     * @param context   调用上下文
     * @return 上传文件
     */
    private MultipartFile requireFile(ActionParameter parameter, ApiActionContext context) {
        if (Objects.isNull(context.multipart())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请使用 multipart/form-data 上传文件");
        }
        MultipartFile file = context.multipart().getFile(parameter.name());
        if (Objects.isNull(file) && parameter.required()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "上传文件不能为空：" + parameter.name());
        }
        return file;
    }

    /**
     * 校验带 @Valid 的请求体以及所有简单参数上的约束
     *
     * @param definition 动作定义
     * @param arguments  参数值
     */
    private void validateArguments(ActionDefinition definition, Object[] arguments) {
        Set<ConstraintViolation<Object>> violations = new LinkedHashSet<>();
        for (int i = 0; i < definition.parameters().size(); i++) {
            ActionParameter parameter = definition.parameters().get(i);
            Object argument = arguments[i];
            boolean implicitCommand = definition.parameters().size() == 1
                    && parameter.source() == ActionParameter.Source.BODY
                    && !parameter.parameter().isAnnotationPresent(RequestBody.class);
            if ((parameter.parameter().isAnnotationPresent(Valid.class) || implicitCommand)
                    && Objects.nonNull(argument)) {
                violations.addAll(validator.validate(argument));
            }
        }
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
