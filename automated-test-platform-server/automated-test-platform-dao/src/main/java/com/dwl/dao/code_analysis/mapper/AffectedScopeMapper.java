package com.dwl.dao.code_analysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import org.apache.ibatis.annotations.Mapper;

/**
 * 影响范围 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface AffectedScopeMapper extends BaseMapper<AffectedScope> {
}