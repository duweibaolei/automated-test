package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 系统资源操作声明
 * <p>
 * 标注在系统资源处理器的处理方法上，声明对应的动作操作类型与读写分类，
 * 由系统资源注册表在启动时建立操作到方法的映射并统一反射分发。
 *
 * @Author ByDWL
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ResourceOperation {

    /**
     * 操作类型
     *
     * @return 操作类型
     */
    ActionOperation value();

    /**
     * 是否为写操作
     *
     * @return 写操作返回 true，查询操作返回 false
     */
    boolean write() default false;
}