package com.dwl.service.system.application.handler.audit;

import com.dwl.model.domain.system.aggregate.AuditLog;
import com.dwl.model.domain.system.repository.AuditLogRepository;
import com.dwl.service.system.application.command.audit.RecordAuditLogCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 记录审计日志命令处理器
 * <p>
 * 写路径聚合校验：module/action 为空时兜底为 unknown, result 为空按 SUCCESS,
 * errorMessage 截断到 500 字符后落库
 *
 * @Author ByDWL
 */
@Schema(description = """
        记录审计日志命令处理器
        
        写路径聚合校验：module/action 为空时兜底为 unknown, result 为空按 SUCCESS,
        errorMessage 截断到 500 字符后落库
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class RecordAuditLogCommandHandler {

    private final AuditLogRepository auditLogRepository;

    /**
     * 处理记录审计日志命令
     *
     * @param command 记录审计日志命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(RecordAuditLogCommand command) {
        AuditLog auditLog = RecordAuditLogCommand.of(command);
        auditLogRepository.save(auditLog);
    }

}
