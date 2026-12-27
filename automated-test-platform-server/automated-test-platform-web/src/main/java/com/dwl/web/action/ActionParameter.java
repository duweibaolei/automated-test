package com.dwl.web.action;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Parameter;
import java.util.Objects;

/**
 * 接口动作参数定义
 *
 * @param parameter    原始方法参数
 * @param source       参数来源
 * @param name         参数名称
 * @param required     是否必填
 * @param defaultValue 默认值
 * @Author ByDWL
 */
public record ActionParameter(Parameter parameter, Source source, String name,
                              boolean required, String defaultValue) {

    /**
     * 解析方法参数的绑定信息
     *
     * @param parameter 方法参数
     * @return 动作参数定义
     */
    static ActionParameter from(Parameter parameter) {
        PathVariable pathVariable = parameter.getAnnotation(PathVariable.class);
        if (Objects.nonNull(pathVariable)) {
            return new ActionParameter(parameter, Source.PATH,
                    name(pathVariable.value(), parameter), pathVariable.required(), null);
        }
        RequestParam requestParam = parameter.getAnnotation(RequestParam.class);
        if (Objects.nonNull(requestParam)) {
            Source source = MultipartFile.class.isAssignableFrom(parameter.getType())
                    ? Source.FILE : Source.QUERY;
            return new ActionParameter(parameter, source,
                    name(requestParam.value(), parameter), requestParam.required(),
                    defaultValue(requestParam.defaultValue()));
        }
        RequestPart requestPart = parameter.getAnnotation(RequestPart.class);
        if (Objects.nonNull(requestPart)) {
            Source source = MultipartFile.class.isAssignableFrom(parameter.getType())
                    ? Source.FILE : Source.BODY;
            return new ActionParameter(parameter, source,
                    name(requestPart.value(), parameter), requestPart.required(), null);
        }
        RequestHeader requestHeader = parameter.getAnnotation(RequestHeader.class);
        if (Objects.nonNull(requestHeader)) {
            return new ActionParameter(parameter, Source.HEADER,
                    name(requestHeader.value(), parameter), requestHeader.required(),
                    defaultValue(requestHeader.defaultValue()));
        }
        RequestBody requestBody = parameter.getAnnotation(RequestBody.class);
        if (Objects.nonNull(requestBody)) {
            return new ActionParameter(parameter, Source.BODY,
                    name(null, parameter), requestBody.required(), null);
        }
        Class<?> type = parameter.getType();
        if (Authentication.class.isAssignableFrom(type)) {
            return new ActionParameter(parameter, Source.SECURITY_CONTEXT,
                    parameter.getName(), false, null);
        }
        Source source = MultipartFile.class.isAssignableFrom(type)
                ? Source.FILE
                : BeanUtils.isSimpleProperty(type) ? Source.QUERY : Source.BODY;
        return new ActionParameter(parameter, source, parameter.getName(), true, null);
    }

    /**
     * 解析注解默认值，Spring 的 DEFAULT_NONE 表示未配置默认值
     *
     * @param value 注解中的默认值
     * @return 实际默认值，未配置时返回 null
     */
    private static String defaultValue(String value) {
        return ValueConstants.DEFAULT_NONE.equals(value)
                ? null : value;
    }

    /**
     * 获取参数名称，注解未指定时使用编译器保留的参数名
     *
     * @param explicitName 注解显式名称
     * @param parameter    方法参数
     * @return 参数名称
     */
    private static String name(String explicitName, Parameter parameter) {
        return Objects.isNull(explicitName) || explicitName.isBlank()
                ? parameter.getName() : explicitName;
    }

    /**
     * 参数来源
     */
    @Schema(description = "动作参数来源")
    public enum Source {
        /** 请求体 */
        BODY,
        /** 路径参数 */
        PATH,
        /** 查询参数 */
        QUERY,
        /** 请求头 */
        HEADER,
        /** 上传文件 */
        FILE,
        /** 安全上下文 */
        SECURITY_CONTEXT
    }
}
