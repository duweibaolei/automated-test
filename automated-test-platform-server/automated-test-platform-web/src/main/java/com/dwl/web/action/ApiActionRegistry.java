package com.dwl.web.action;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;
import java.util.*;

/**
 * 接口动作注册表
 * <p>
 * 启动时收集所有动作提供器中的公开方法，重复动作或非法方法签名会直接阻止应用启动。
 *
 * @Author ByDWL
 */
@Component
public class ApiActionRegistry {

    private final Map<String, Map<String, ActionDefinition>> domains = new HashMap<>();

    /**
     * 注册全部动作提供器
     *
     * @param providers Spring 容器中的动作提供器
     */
    public ApiActionRegistry(List<ApiActionProvider> providers) {
        for (ApiActionProvider provider : providers) {
            registerProvider(provider);
        }
    }

    /**
     * 获取全部已注册动作
     *
     * @return 业务域到动作编码再到动作定义的只读视图
     */
    public Map<String, Map<String, ActionDefinition>> definitions() {
        return Collections.unmodifiableMap(domains);
    }

    /**
     * 查找动作定义
     *
     * @param domain 业务域
     * @param action 动作编码
     * @return 动作定义
     */
    public ActionDefinition find(String domain, String action) {
        Map<String, ActionDefinition> actions = domains.get(domain);
        if (Objects.isNull(actions)) {
            throw unsupported(domain, action);
        }
        ActionDefinition definition = actions.get(action);
        if (Objects.isNull(definition)) {
            throw unsupported(domain, action);
        }
        return definition;
    }

    /**
     * 注册单个提供器
     *
     * @param provider 动作提供器
     */
    private void registerProvider(ApiActionProvider provider) {
        Class<?> targetClass = AopUtils.getTargetClass(provider);
        ReflectionUtils.doWithMethods(targetClass, method -> registerMethod(provider, method),
                method -> Objects.nonNull(AnnotationUtils.findAnnotation(method, ApiAction.class)));
    }

    /**
     * 注册动作方法
     *
     * @param provider 提供器实例
     * @param method   动作方法
     */
    private void registerMethod(ApiActionProvider provider, Method method) {
        ApiAction annotation = AnnotationUtils.findAnnotation(method, ApiAction.class);
        String domain = domainOf(provider);
        String resource = resourceName(provider);
        Method invocableMethod = AopUtils.selectInvocableMethod(method, provider.getClass());
        List<ActionParameter> parameters = Arrays.stream(method.getParameters())
                .map(ActionParameter::from)
                .toList();
        ActionDefinition definition = new ActionDefinition(
                provider, invocableMethod, parameters, annotation.open());
        Map<String, ActionDefinition> actions = domains.computeIfAbsent(domain, key -> new HashMap<>());
        for (String action : actionNames(resource, method, annotation.value())) {
            if (Objects.nonNull(actions.putIfAbsent(action, definition))) {
                throw new IllegalStateException("接口动作重复注册：domain=" + domain + "，action=" + action);
            }
        }
    }

    /**
     * 生成动作编码
     *
     * @param resource       提供器
     * @param method         方法
     * @param explicitValues 显式动作编码
     * @return 动作编码
     */
    private List<String> actionNames(String resource, Method method, String[] explicitValues) {
        if (explicitValues.length == 0) {
            return List.of(resource + "." + method.getName());
        }
        return Arrays.stream(explicitValues).map(value -> value.contains(".")
                ? value : resource + "." + value).toList();
    }

    /**
     * 获取动作资源名
     *
     * @param provider 提供器
     * @return 资源名
     */
    private String resourceName(ApiActionProvider provider) {
        Class<?> targetClass = AopUtils.getTargetClass(provider);
        ApiDomain domain = AnnotatedElementUtils.findMergedAnnotation(targetClass, ApiDomain.class);
        if (Objects.nonNull(domain) && !domain.resource().isBlank()) {
            return domain.resource();
        }
        String simpleName = targetClass.getSimpleName();
        String resource = simpleName.replaceFirst("(Controller|ActionProvider)$", "");
        return Character.toLowerCase(resource.charAt(0)) + resource.substring(1);
    }

    /**
     * 获取提供器声明的业务域
     *
     * @param provider 提供器
     * @return 业务域编码
     */
    private String domainOf(ApiActionProvider provider) {
        ApiDomain domain = AnnotatedElementUtils.findMergedAnnotation(AopUtils.getTargetClass(provider), ApiDomain.class);
        if (Objects.isNull(domain)) {
            throw new IllegalStateException("动作提供器缺少 @ApiDomain：" + provider.getClass());
        }
        return domain.code();
    }

    /**
     * 构造不支持动作异常
     *
     * @param domain 业务域
     * @param action 动作编码
     * @return 业务异常
     */
    private BusinessException unsupported(String domain, String action) {
        return new BusinessException(ErrorCode.BAD_REQUEST,
                "不支持的接口动作：domain=" + domain + "，action=" + action);
    }
}
