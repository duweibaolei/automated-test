package com.dwl.dao.execution.mapper.node;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import org.apache.ibatis.annotations.Mapper;

/**
 * 执行节点 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface ExecNodeMapper extends BaseMapper<ExecNode> {
}