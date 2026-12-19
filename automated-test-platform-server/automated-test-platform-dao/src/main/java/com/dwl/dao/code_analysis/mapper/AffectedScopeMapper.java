package com.dwl.dao.code_analysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 影响范围 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "影响范围 Mapper 接口")
@Mapper
public interface AffectedScopeMapper extends BaseMapper<AffectedScope> {
}
