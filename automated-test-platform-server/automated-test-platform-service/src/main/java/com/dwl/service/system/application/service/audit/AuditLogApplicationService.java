package com.dwl.service.system.application.service.audit;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.system.application.command.audit.RecordAuditLogCommand;
import com.dwl.service.system.application.handler.audit.AuditLogPageQueryHandler;
import com.dwl.service.system.application.handler.audit.RecordAuditLogCommandHandler;
import com.dwl.service.system.application.query.audit.AuditLogPageQuery;
import com.dwl.service.system.application.vo.audit.AuditLogVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 审计日志应用服务
 * <p>
 * 系统管理域审计日志的应用服务入口，Controller 唯一依赖的对象。
 * 写操作走 RecordAuditLogCommandHandler，读操作走 AuditLogPageQueryHandler
 *
 * @Author ByDWL
 */
@Schema(description = """
        审计日志应用服务
        
        系统管理域审计日志的应用服务入口，Controller 唯一依赖的对象。
        写操作走 RecordAuditLogCommandHandler，读操作走 AuditLogPageQueryHandler
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogApplicationService implements ApplicationService {

    /** 协作依赖：{@link RecordAuditLogCommandHandler} */
    private final RecordAuditLogCommandHandler recordAuditLogCommandHandler;
    /** 协作依赖：{@link AuditLogPageQueryHandler} */
    private final AuditLogPageQueryHandler auditLogPageQueryHandler;

    /**
     * 记录审计日志
     *
     * @param command 记录审计日志命令
     */
    public void record(RecordAuditLogCommand command) {
        recordAuditLogCommandHandler.handle(command);
    }

    /**
     * 分页查询审计日志
     *
     * @param query 审计日志分页查询
     * @return 分页审计日志列表
     */
    public PageResult<AuditLogVO> page(AuditLogPageQuery query) {
        return auditLogPageQueryHandler.handle(query);
    }
}
