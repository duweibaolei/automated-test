package com.dwl.web.action;

import com.dwl.common.constant.common.ActionConstant;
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
 * 启动时收集所有动作提供器中的公开方法，按业务模块编码分组并建立全局动作索引；
 * 重复动作或非法方法签名会直接阻止应用启动，保证统一调度入口按动作编码唯一定位。
 *
 * @Author ByDWL
 */
@Component
public class ApiActionRegistry {

    /**
     * 动作提供器所在 web 子包到业务模块编码的映射
     */
    private static final Map<String, String> PACKAGE_MODULES = Map.of(
            "system", ActionConstant.MODULE_SYSTEM,
            "code_analysis", ActionConstant.MODULE_CODE_ANALYSIS,
            "test_management", ActionConstant.MODULE_TEST_MANAGEMENT,
            "execution", ActionConstant.MODULE_EXECUTION,
            "quality", ActionConstant.MODULE_QUALITY,
            "agent", ActionConstant.MODULE_AGENT,
            "knowledge", ActionConstant.MODULE_KNOWLEDGE,
            "crud", ActionConstant.MODULE_COMMON);

    /**
     * 按模块分组的动作定义表
     */
    private final Map<String, Map<String, ActionDefinition>> modules = new LinkedHashMap<>();
    /**
     * 按动作名索引的动作定义表
     */
    private final Map<String, ActionDefinition> actions = new LinkedHashMap<>();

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
     * 获取全部已注册动作，按业务模块分组
     *
     * @return 业务模块编码到动作编码再到动作定义的只读视图
     */
    public Map<String, Map<String, ActionDefinition>> definitions() {
        Map<String, Map<String, ActionDefinition>> snapshot = new LinkedHashMap<>();
        modules.forEach((module, moduleActions) ->
                snapshot.put(module, Collections.unmodifiableMap(moduleActions)));
        return Collections.unmodifiableMap(snapshot);
    }

    /**
     * 按动作编码查找动作定义
     * <p>
     * 统一调度入口只认动作编码；动作编码在全部业务模块内全局唯一。
     *
     * @param action 动作编码
     * @return 动作定义
     */
    public ActionDefinition find(String action) {
        ActionDefinition definition = actions.get(action);
        if (Objects.isNull(definition)) {
            throw unsupported(action);
        }
        return definition;
    }

    /**
     * 按业务模块与动作编码查找动作定义
     *
     * @param module 业务模块编码
     * @param action 动作编码
     * @return 动作定义
     */
    public ActionDefinition find(String module, String action) {
        Map<String, ActionDefinition> moduleActions = modules.get(module);
        if (Objects.isNull(moduleActions)) {
            throw unsupported(action);
        }
        ActionDefinition definition = moduleActions.get(action);
        if (Objects.isNull(definition)) {
            throw unsupported(action);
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
        String module = moduleOf(provider);
        String resource = resourceName(provider);
        Method invocableMethod = AopUtils.selectInvocableMethod(method, provider.getClass());
        List<ActionParameter> parameters = Arrays.stream(method.getParameters())
                .map(ActionParameter::from)
                .toList();
        ActionDefinition definition = new ActionDefinition(
                module, provider, invocableMethod, parameters, annotation.open());
        Map<String, ActionDefinition> moduleActions = modules.computeIfAbsent(module, key -> new LinkedHashMap<>());
        for (String action : actionNames(resource, method, annotation.value())) {
            ActionDefinition existing = actions.putIfAbsent(action, definition);
            if (Objects.nonNull(existing)) {
                throw new IllegalStateException("接口动作重复注册：action=" + action
                        + "，module=" + existing.module() + " 与 module=" + module);
            }
            moduleActions.put(action, definition);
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
     * 解析提供器所属的业务模块编码
     * <p>
     * 注解显式声明非默认 code 时以注解为准；否则按提供器所在 web 子包推导，
     * 使各域动作提供器无需重复声明即可归属对应业务模块
     *
     * @param provider 提供器
     * @return 业务模块编码
     */
    private String moduleOf(ApiActionProvider provider) {
        Class<?> targetClass = AopUtils.getTargetClass(provider);
        ApiDomain domain = AnnotatedElementUtils.findMergedAnnotation(targetClass, ApiDomain.class);
        if (Objects.isNull(domain)) {
            throw new IllegalStateException("动作提供器缺少 @ApiDomain：" + provider.getClass());
        }
        if (!ActionConstant.API_DOMAIN.equals(domain.code())) {
            return domain.code();
        }
        String[] segments = targetClass.getPackageName().split("\\.");
        for (int i = 0; i < segments.length - 1; i++) {
            if ("web".equals(segments[i])) {
                return PACKAGE_MODULES.getOrDefault(segments[i + 1], ActionConstant.API_DOMAIN);
            }
        }
        return ActionConstant.API_DOMAIN;
    }

    /**
     * 构造不支持动作异常
     *
     * @param action 动作编码
     * @return 业务异常
     */
    private BusinessException unsupported(String action) {
        return new BusinessException(ErrorCode.BAD_REQUEST,
                "不支持的接口动作：action=" + action);
    }
}
