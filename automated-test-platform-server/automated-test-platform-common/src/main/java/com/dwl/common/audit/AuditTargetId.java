package com.dwl.common.audit;


import io.swagger.v3.oas.annotations.media.Schema;

import java.lang.annotation.*;

/**
 * 审计对象 ID 参数注解
 * <p>
 * 标注在被审计方法的参数上，切面从该参数提取操作对象 ID，
 * 支持 Number/String 直接取值，其他对象依次尝试 getUsername()/getName()/getId()/getCaseId()。
 *
 * @Author ByDWL
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Schema(description = """
        审计对象 ID 参数注解
        
        标注在被审计方法的参数上，切面从该参数提取操作对象 ID，
        支持 Number/String 直接取值，其他对象依次尝试 getUsername()/getName()/getId()/getCaseId()。
        """)
public @interface AuditTargetId {
}
