package com.dwl.common.audit;

/**
 * 审计动作请求提供者
 * <p>
 * 由统一动作请求实现，审计切面据此提取实际操作类型与目标，避免反射读取请求体中的业务字段。
 *
 * @Author ByDWL
 */
public interface AuditActionAware {

    /**
     * 获取追加到审计动作编码后的操作值
     *
     * @return 操作值
     */
    String auditAction();

    /**
     * 获取审计目标标识
     *
     * @return 目标 ID、用户名或其他可追溯标识，不存在时返回 null
     */
    default String auditTargetId() {
        return null;
    }

    /**
     * 获取审计对象类型，优先于审计注解中的固定类型
     *
     * @return 对象类型，不需要覆盖时返回 null
     */
    default String auditTargetType() {
        return null;
    }
}
