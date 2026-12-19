package com.dwl.web.action;

import io.swagger.v3.oas.annotations.media.Schema;

import java.lang.annotation.*;

/**
 * 统一接口动作注解
 * <p>
 * 一个方法可以声明多个动作模式；使用“资源.*”时由同一处理器承接该资源的全部操作。
 * value 为空时按“类名去掉 Controller 或 ActionProvider + 方法名”生成动作编码。
 *
 * @Author ByDWL
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Schema(description = """
        统一接口动作注解
        
        一个方法可以声明多个动作模式；使用“资源.*”时由同一处理器承接该资源的全部操作。
        value 为空时按“类名去掉 Controller 或 ActionProvider + 方法名”生成动作编码。
        """)
public @interface ApiAction {

    /**
     * 动作编码或动作模式
     *
     * @return 动作编码数组
     */
    String[] value() default {};

    /**
     * 是否允许通过开放协议入口调用
     *
     * @return 是否开放
     */
    boolean open() default false;
}
