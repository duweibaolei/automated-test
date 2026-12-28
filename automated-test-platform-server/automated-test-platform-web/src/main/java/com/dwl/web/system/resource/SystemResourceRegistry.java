package com.dwl.web.system.resource;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.exception.BusinessException;
import com.dwl.web.system.action.SystemActionRequest;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 系统资源处理器注册表
 * <p>
 * 启动时通过反射扫描全部系统资源处理器上的 {@link SystemResource} 与 {@link ResourceOperation} 注解，
 * 建立资源、操作类型到处理方法的映射；重复资源或重复操作直接阻止应用启动，请求阶段按缓存映射反射调用。
 *
 * @Author ByDWL
 */
@Component
public class SystemResourceRegistry {

    /**
     * 资源编码到资源定义的映射
     */
    private final Map<String, ResourceDefinition> definitions = new HashMap<>();

    /**
     * 注册资源处理器
     *
     * @param resourceHandlers 全部系统资源处理器
     */
    public SystemResourceRegistry(List<SystemResourceHandler> resourceHandlers) {
        for (SystemResourceHandler handler : resourceHandlers) {
            register(handler);
        }
    }

    /**
     * 获取资源读取权限码
     *
     * @param resource 资源编码
     * @return 读取权限码，未配置时返回 null
     */
    public String readAuthority(String resource) {
        return require(resource).readAuthority();
    }

    /**
     * 获取资源写入权限码
     *
     * @param resource 资源编码
     * @return 写入权限码，未配置时返回 null
     */
    public String writeAuthority(String resource) {
        return require(resource).writeAuthority();
    }

    /**
     * 执行资源查询
     *
     * @param request 系统动作请求
     * @return 业务数据
     */
    public Object query(SystemActionRequest request) {
        return invoke(require(request.resource()), request, false);
    }

    /**
     * 执行资源写操作
     *
     * @param request 系统动作请求
     * @return 业务数据
     */
    public Object command(SystemActionRequest request) {
        return invoke(require(request.resource()), request, true);
    }

    /**
     * 注册单个资源处理器并校验注解配置
     *
     * @param handler 资源处理器
     */
    private void register(SystemResourceHandler handler) {
        Class<?> targetClass = AopUtils.getTargetClass(handler);
        SystemResource resourceAnnotation = AnnotationUtils.findAnnotation(targetClass, SystemResource.class);
        if (Objects.isNull(resourceAnnotation)) {
            throw new IllegalStateException("系统资源处理器缺少 @SystemResource 注解：" + targetClass.getName());
        }
        String resource = resourceAnnotation.value().getCode();
        Map<ActionOperation, Method> queryMethods = new EnumMap<>(ActionOperation.class);
        Map<ActionOperation, Method> commandMethods = new EnumMap<>(ActionOperation.class);
        ReflectionUtils.doWithMethods(targetClass, method -> registerOperation(
                resource, method, queryMethods, commandMethods), ReflectionUtils.USER_DECLARED_METHODS);
        ResourceDefinition definition = new ResourceDefinition(
                handler,
                resource,
                normalizeAuthority(resourceAnnotation.readAuthority()),
                normalizeAuthority(resourceAnnotation.writeAuthority()),
                queryMethods,
                commandMethods);
        if (Objects.nonNull(definitions.putIfAbsent(resource, definition))) {
            throw new IllegalStateException("系统资源处理器重复注册：" + resource);
        }
    }

    /**
     * 注册单个操作方法
     *
     * @param resource       资源编码
     * @param method         处理方法
     * @param queryMethods   查询操作方法表
     * @param commandMethods 写操作方法表
     */
    private void registerOperation(String resource, Method method,
                                   Map<ActionOperation, Method> queryMethods,
                                   Map<ActionOperation, Method> commandMethods) {
        ResourceOperation operation = AnnotatedElementUtils.findMergedAnnotation(method, ResourceOperation.class);
        if (Objects.isNull(operation)) {
            return;
        }
        if (method.getParameterCount() != 1
                || !SystemActionRequest.class.equals(method.getParameterTypes()[0])) {
            throw new IllegalStateException("系统资源操作方法签名非法：" + resource + "." + method.getName());
        }
        ReflectionUtils.makeAccessible(method);
        Map<ActionOperation, Method> target = operation.write() ? commandMethods : queryMethods;
        if (Objects.nonNull(target.putIfAbsent(operation.value(), method))) {
            throw new IllegalStateException("系统资源操作重复注册：" + resource + "."
                    + operation.value().getCode());
        }
    }

    /**
     * 查找资源定义
     *
     * @param resource 资源编码
     * @return 资源定义
     */
    private ResourceDefinition require(String resource) {
        ResourceDefinition definition = definitions.get(resource);
        if (Objects.isNull(definition)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的系统资源：" + resource);
        }
        return definition;
    }

    /**
     * 反射调用资源操作方法
     *
     * @param definition 资源定义
     * @param request    系统动作请求
     * @param write      是否为写操作
     * @return 业务数据
     */
    private Object invoke(ResourceDefinition definition, SystemActionRequest request, boolean write) {
        ActionOperation operation = ActionOperation.fromCode(request.operation());
        Map<ActionOperation, Method> methods = write ? definition.commandMethods() : definition.queryMethods();
        Method method = Objects.isNull(operation) ? null : methods.get(operation);
        if (Objects.isNull(method)) {
            String category = write ? "写操作" : "查询操作";
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "不支持的" + definition.resource() + " " + category + "：" + request.operation());
        }
        try {
            return method.invoke(definition.handler(), request);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("系统资源动作调用失败：" + definition.resource() + "." + method.getName(),
                    cause);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("系统资源动作调用失败：" + definition.resource() + "." + method.getName(),
                    exception);
        }
    }

    /**
     * 规范化权限码，空字符串按未配置处理
     *
     * @param authority 权限码
     * @return 权限码或 null
     */
    private String normalizeAuthority(String authority) {
        return Objects.isNull(authority) || authority.isBlank() ? null : authority;
    }

    /**
     * 系统资源定义
     *
     * @param handler        处理器实例
     * @param resource       资源编码
     * @param readAuthority  读取权限码
     * @param writeAuthority 写入权限码
     * @param queryMethods   查询操作方法表
     * @param commandMethods 写操作方法表
     * @Author ByDWL
     */
    private record ResourceDefinition(SystemResourceHandler handler,
                                      String resource,
                                      String readAuthority,
                                      String writeAuthority,
                                      Map<ActionOperation, Method> queryMethods,
                                      Map<ActionOperation, Method> commandMethods) {
    }
}