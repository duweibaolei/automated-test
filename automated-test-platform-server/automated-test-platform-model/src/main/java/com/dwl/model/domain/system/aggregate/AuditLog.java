package com.dwl.model.domain.system.aggregate;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.FIELD_IS_DELETE;

/**
 * 操作审计日志聚合根
 * <p>
 * 系统管理域的聚合根，用于记录系统的关键操作。
 * 需要明确的是审计日志只新增，不删除。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@TableName(value = "sys_audit_log",
        excludeProperty = {FIELD_IS_DELETE})
@Schema(description = """
        操作审计日志聚合根
        
        系统管理域的聚合根，用于记录系统的关键操作。
        需要明确的是审计日志只新增，不删除。
        """)
public class AuditLog extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 操作人 ID
     */
    @Schema(description = "操作人 ID",
            example = "1")
    private Long operatorId;

    /**
     * 操作人账号
     */
    @Schema(description = "操作人账号",
            example = "admin")
    private String operatorName;

    /**
     * 业务模块
     */
    @Schema(description = "业务模块",
            example = "system")
    private String module;

    /**
     * 操作动作
     */
    @Schema(description = "操作动作",
            example = "user_create")
    private String action;

    /**
     * 操作对象类型
     */
    @Schema(description = "操作对象类型",
            example = "user")
    private String targetType;

    /**
     * 操作对象 ID
     */
    @Schema(description = "操作对象 ID",
            example = "1")
    private String targetId;

    /**
     * HTTP 方法
     */
    @Schema(description = "HTTP 方法",
            example = "POST")
    private String requestMethod;

    /**
     * 请求路径
     */
    @Schema(description = "请求路径",
            example = "/api/system/users")
    private String requestPath;

    /**
     * 来源 IP
     */
    @Schema(description = "来源 IP",
            example = "127.0.0.1")
    private String sourceIp;

    /**
     * 结果：SUCCESS/FAILURE
     */
    @Schema(description = "结果：SUCCESS/FAILURE",
            example = "SUCCESS")
    private String result;

    /**
     * 失败原因
     */
    @Schema(description = "失败原因",
            example = "java.lang.IllegalArgumentException: invalid id")
    private String errorMessage;

    /**
     * 耗时（毫秒）
     */
    @Schema(description = "耗时（毫秒）",
            example = "23")
    private Integer durationMs;

}
