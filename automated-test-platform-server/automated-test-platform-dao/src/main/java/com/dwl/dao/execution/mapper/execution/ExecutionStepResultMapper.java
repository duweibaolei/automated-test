package com.dwl.dao.execution.mapper.execution;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.entity.ExecutionStepResult;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 执行步骤结果 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "执行步骤结果 Mapper 接口")
@Mapper
public interface ExecutionStepResultMapper extends BaseMapper<ExecutionStepResult> {
}
