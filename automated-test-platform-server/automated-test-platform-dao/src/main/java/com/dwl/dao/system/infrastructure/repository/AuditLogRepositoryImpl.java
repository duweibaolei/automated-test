package com.dwl.dao.system.infrastructure.repository;


import com.dwl.dao.system.mapper.audit.AuditLogMapper;
import com.dwl.model.domain.system.aggregate.AuditLog;
import com.dwl.model.domain.system.repository.AuditLogRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 操作审计日志仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 AuditLogRepository 接口。
 *
 * @Author ByDWL
 */
@Schema(description = """
        操作审计日志仓储实现
        
        基础设施层，实现领域层定义的 AuditLogRepository 接口。
        """)
@Repository
@RequiredArgsConstructor
public class AuditLogRepositoryImpl implements AuditLogRepository {

    private final AuditLogMapper auditLogMapper;

    /**
     * 保存审计日志（仅新增）
     *
     * @param auditLog 审计日志聚合根
     * @return 审计日志聚合根
     */
    @Override
    public AuditLog save(AuditLog auditLog) {
        auditLogMapper.insert(auditLog);
        return auditLog;
    }
}
