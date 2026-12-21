package com.dwl.dao.system.mapper.environment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.Environment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 环境配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface EnvironmentMapper extends BaseMapper<Environment> {
}