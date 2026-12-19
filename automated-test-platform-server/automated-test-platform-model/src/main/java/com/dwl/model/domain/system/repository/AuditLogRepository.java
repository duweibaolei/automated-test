package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.AuditLog;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 操作审计日志仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 AuditLogRepositoryImpl，审计日志只追加不进行修改。
 *
 * @Author ByDWL
 */
@Schema(description = """
        操作审计日志仓储接口
        
        定义在领域层，实现在基础设施层 AuditLogRepositoryImpl，审计日志只追加不进行修改。
        """)
public interface AuditLogRepository extends Repository<AuditLog, Long> {
}
