package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 报告执行关联 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "报告执行关联 Mapper 接口")
@Mapper
public interface ReportExecutionRelationMapper extends BaseMapper<ReportExecutionRelation> {
}
