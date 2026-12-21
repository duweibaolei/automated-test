package com.dwl.dao.system.mapper.audit;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.AuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作审计日志 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}