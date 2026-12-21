package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import org.apache.ibatis.annotations.Mapper;

/**
 * 质量日统计 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface QualityDailyStatsMapper extends BaseMapper<QualityDailyStats> {
}