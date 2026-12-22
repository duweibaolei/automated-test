package com.dwl.web.action;

import java.lang.reflect.Method;
import java.util.List;

/**
 * 接口动作定义
 *
 * @param module     所属业务模块编码
 * @param target     动作提供器实例
 * @param method     可调用方法
 * @param parameters 参数定义
 * @param open       是否允许免登录的开放协议调用
 * @Author ByDWL
 */
public record ActionDefinition(String module, Object target, Method method,
                               List<ActionParameter> parameters, boolean open) {
}
