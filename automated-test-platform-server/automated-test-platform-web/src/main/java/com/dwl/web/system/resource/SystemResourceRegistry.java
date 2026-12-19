package com.dwl.web.system.resource;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 系统资源处理器注册表
 * <p>
 * 启动时收集全部资源处理器，重复资源名直接阻止应用启动。
 *
 * @Author ByDWL
 */
@Component
public class SystemResourceRegistry {

    /**
     * 资源处理器映射
     */
    private final Map<String, SystemResourceHandler> handlers = new HashMap<>();

    /**
     * 注册资源处理器
     *
     * @param resourceHandlers 全部系统资源处理器
     */
    public SystemResourceRegistry(List<SystemResourceHandler> resourceHandlers) {
        for (SystemResourceHandler handler : resourceHandlers) {
            if (Objects.nonNull(handlers.putIfAbsent(handler.resource(), handler))) {
                throw new IllegalStateException("系统资源处理器重复注册：" + handler.resource());
            }
        }
    }

    /**
     * 查找资源处理器
     *
     * @param resource 资源名称
     * @return 资源处理器
     */
    public SystemResourceHandler get(String resource) {
        SystemResourceHandler handler = handlers.get(resource);
        if (Objects.isNull(handler)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的系统资源：" + resource);
        }
        return handler;
    }
}
