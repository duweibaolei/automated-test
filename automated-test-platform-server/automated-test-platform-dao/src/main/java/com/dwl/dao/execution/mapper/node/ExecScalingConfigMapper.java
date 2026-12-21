package com.dwl.dao.execution.mapper.node;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.aggregate.ExecScalingConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 执行节点弹性伸缩配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface ExecScalingConfigMapper extends BaseMapper<ExecScalingConfig> {
}