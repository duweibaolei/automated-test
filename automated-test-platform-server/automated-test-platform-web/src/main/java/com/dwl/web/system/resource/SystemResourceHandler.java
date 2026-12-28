package com.dwl.web.system.resource;

/**
 * 系统资源处理器
 * <p>
 * 每种资源实现一个处理器 Bean，并通过类上的 {@link SystemResource} 与方法上的
 * {@link ResourceOperation} 声明资源元数据及查询、写入分支，由系统资源注册表统一反射分发。
 *
 * @Author ByDWL
 */
public interface SystemResourceHandler {
}