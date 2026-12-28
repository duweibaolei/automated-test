package com.dwl.web.system.resource;

import com.dwl.common.enums.system.resource.SystemResourceType;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 系统资源声明
 * <p>
 * 标注在系统资源处理器类上，声明资源编码与读写权限码，由系统资源注册表在启动时反射扫描。
 *
 * @Author ByDWL
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface SystemResource {

    /**
     * 资源类型
     *
     * @return 资源类型
     */
    SystemResourceType value();

    /**
     * 读取权限码，空字符串表示登录即可访问
     *
     * @return 读取权限码
     */
    String readAuthority() default "";

    /**
     * 写入权限码，空字符串表示不开放写操作
     *
     * @return 写入权限码
     */
    String writeAuthority() default "";
}