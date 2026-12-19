package com.dwl.model.domain.quality.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * 质量日统计仓储接口
 *
 * @Author ByDWL
 */
@Schema(description = "质量日统计仓储接口")
public interface QualityDailyStatsRepository extends Repository<QualityDailyStats, Long> {

    /**
     * 按统计日期与环境/浏览器维度查找日统计
     *
     * @param statDate    统计日期
     * @param envId       执行环境 ID，0 表示未指定
     * @param browserType 浏览器类型
     * @return 日统计聚合根，未找到返回 null
     */
    QualityDailyStats findByDimension(LocalDate statDate, Long envId, String browserType);
}
