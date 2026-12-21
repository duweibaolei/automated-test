package com.dwl.dao.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.agent.entity.AgentToolCall;
import org.apache.ibatis.annotations.Mapper;

/**
 * Agent 工具调用 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface AgentToolCallMapper extends BaseMapper<AgentToolCall> {
}