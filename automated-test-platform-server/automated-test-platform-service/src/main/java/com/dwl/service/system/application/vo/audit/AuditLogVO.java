package com.dwl.service.system.application.vo.audit;


import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.aggregate.AuditLog;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;

/**
 * 审计日志视图对象
 * <p>
 * 审计业务字段复用 AuditLog 的字段元数据，通过通用 get/set 按名访问。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@NoArgsConstructor
@DynamicFieldSource(value = AuditLog.class, includeSuperclass = false)
@Schema(description = """
        审计日志视图对象
        
        审计业务字段复用 AuditLog 的字段元数据，通过通用 get/set 按名访问。
        """)
public class AuditLogVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 审计日志聚合根转 VO
     *
     * @param auditLog 审计日志聚合根
     * @return 审计日志 VO
     */
    public static AuditLogVO from(AuditLog auditLog) {
        return BeanCopyUtils.copy(auditLog, AuditLogVO.class);
    }
}
