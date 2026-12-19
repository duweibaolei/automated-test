package com.dwl.service.system.application.command.audit;


import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.common.enums.system.AuditResult;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.AuditLog;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.system.AuditConstant.MAX_ERROR_MESSAGE_LENGTH;
import static com.dwl.common.enums.code_analysis.FileChangeType.UNKNOWN;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * 记录审计日志命令
 * <p>
 * 由审计切面组装，交给命令处理器落库；复用 AuditLog 字段并排除内部持久化属性。
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@DynamicFieldSource(value = AuditLog.class, includeSuperclass = false)
@Schema(description = """
        记录审计日志命令
        
        由审计切面组装，交给命令处理器落库；复用 AuditLog 字段并排除内部持久化属性。
        """)
public class RecordAuditLogCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;


    /**
     * 静态工厂方法
     *
     * @param command 记录审计日志命令
     * @return 审计日志命令
     */
    public static AuditLog of(RecordAuditLogCommand command) {
        return BeanCopyUtils.copy(command, AuditLog.class, (source, target) -> {
            target.set(AuditLog::getModule, StringUtils.isNotNull(target.getModule()) ? target.getModule() : UNKNOWN);
            target.set(AuditLog::getAction, StringUtils.isNotNull(target.getAction()) ? target.getAction() : UNKNOWN);
            target.set(AuditLog::getResult, normalizeResult(target.getResult()));
            target.set(AuditLog::getErrorMessage, truncateErrorMessage(target.getErrorMessage()));
        });
    }


    /**
     * 归一化结果，为空按 SUCCESS
     *
     * @param result 结果
     * @return 归一化结果
     */
    private static String normalizeResult(String result) {
        return StringUtils.isNotNull(result) ? result : AuditResult.SUCCESS.getCode();
    }

    /**
     * 截断失败原因到 500 字符
     *
     * @param errorMessage 失败原因
     * @return 截断后的失败原因
     */
    private static String truncateErrorMessage(String errorMessage) {
        if (StringUtils.isNullOrEmpty(errorMessage)) {
            return null;
        }
        return truncate(errorMessage, MAX_ERROR_MESSAGE_LENGTH);
    }


}
