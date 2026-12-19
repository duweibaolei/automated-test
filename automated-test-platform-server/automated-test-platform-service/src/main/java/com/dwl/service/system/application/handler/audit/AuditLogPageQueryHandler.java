package com.dwl.service.system.application.handler.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.dao.system.mapper.audit.AuditLogMapper;
import com.dwl.model.domain.system.aggregate.AuditLog;
import com.dwl.service.system.application.query.audit.AuditLogPageQuery;
import com.dwl.service.system.application.vo.audit.AuditLogVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 审计日志分页查询处理器
 * <p>
 * CQRS 读操作，直接查库组装 VO; 按操作时间倒序、ID 倒序分页
 *
 * @Author ByDWL
 */
@Schema(description = """
        审计日志分页查询处理器
        
        CQRS 读操作，直接查库组装 VO; 按操作时间倒序、ID 倒序分页
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogPageQueryHandler {

    private final AuditLogMapper auditLogMapper;

    /**
     * 处理审计日志分页查询
     *
     * @param query 审计日志分页查询
     * @return 分页审计日志列表
     */
    public PageResult<AuditLogVO> handle(AuditLogPageQuery query) {
        LambdaQueryWrapper<AuditLog> wrapper = new LambdaQueryWrapper<AuditLog>()
                .orderByDesc(AuditLog::getCreatedAt)
                .orderByDesc(AuditLog::getId);
        return PageQueryExecutor.execute(auditLogMapper, query, wrapper, AuditLogVO::from);
    }
}
