package com.dwl.common.audit;

import java.lang.annotation.*;

/**
 * 审计动作后缀参数
 * <p>
 * 标注在统一流转动作的操作类型参数上，由审计切面将实际操作值追加到动作编码后。
 *
 * @Author ByDWL
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditActionParam {
}
