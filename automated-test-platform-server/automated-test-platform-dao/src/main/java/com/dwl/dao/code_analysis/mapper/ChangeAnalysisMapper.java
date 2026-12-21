package com.dwl.dao.code_analysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import org.apache.ibatis.annotations.Mapper;

/**
 * 变更分析 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface ChangeAnalysisMapper extends BaseMapper<ChangeAnalysis> {
}