package com.dwl.dao.system.mapper.environment;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.Environment;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 环境配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
@Schema(description = "环境配置 Mapper 接口")
public interface EnvironmentMapper extends BaseMapper<Environment> {
}
