package com.dwl.dao.execution.mapper.debug;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import org.apache.ibatis.annotations.Mapper;

/**
 * 单步调试会话 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface DebugSessionMapper extends BaseMapper<DebugSession> {
}