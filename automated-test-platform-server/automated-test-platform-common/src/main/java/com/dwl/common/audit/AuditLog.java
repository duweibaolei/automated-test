package com.dwl.common.audit;


import io.swagger.v3.oas.annotations.media.Schema;

import java.lang.annotation.*;

/**
 * 操作审计注解
 * <p>
 * 标注在 Controller 方法上，由切面在方法执行前后记录审计日志，
 * 只记录元信息，禁止记录请求体、响应体、密码与令牌。
 *
 * @Author ByDWL
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Schema(description = """
        操作审计注解
        
        标注在 Controller 方法上，由切面在方法执行前后记录审计日志，
        只记录元信息，禁止记录请求体、响应体、密码与令牌。
        """)
public @interface AuditLog {

    /**
     * 业务模块
     *
     * @return 业务模块编码
     */
    String module();

    /**
     * 操作动作
     *
     * @return 操作动作编码
     */
    String action();

    /**
     * 操作对象类型
     *
     * @return 操作对象类型编码
     */
    String targetType() default "";
}
