package com.dwl.dao.quality.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.quality.mapper.QualityDailyStatsMapper;
import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import com.dwl.model.domain.quality.repository.QualityDailyStatsRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static com.dwl.common.constant.common.DaoConstant.LIMIT_ONE;

/**
 * 质量日统计仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 QualityDailyStatsRepository 接口。
 *
 * @Author ByDWL
 */
@Schema(description = """
        质量日统计仓储实现
        
        基础设施层，实现领域层定义的 QualityDailyStatsRepository 接口。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class QualityDailyStatsRepositoryImpl implements QualityDailyStatsRepository {

    private final QualityDailyStatsMapper qualityDailyStatsMapper;

    /**
     * 根据 ID 查找日统计
     *
     * @param id 统计 ID
     * @return 日统计聚合根，未找到返回 null
     */
    @Override
    public QualityDailyStats findById(Long id) {
        return qualityDailyStatsMapper.selectById(id);
    }

    /**
     * 保存日统计（新增或更新）
     *
     * @param stats 日统计聚合根
     * @return 保存后的日统计
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QualityDailyStats save(QualityDailyStats stats) {
        qualityDailyStatsMapper.insertOrUpdate(stats);
        return stats;
    }

    /**
     * 根据 ID 删除日统计（逻辑删除）
     *
     * @param id 统计 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        qualityDailyStatsMapper.deleteById(id);
    }

    /**
     * 判断日统计是否存在
     *
     * @param id 统计 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return qualityDailyStatsMapper.exists(new LambdaQueryWrapper<QualityDailyStats>()
                .eq(QualityDailyStats::getId, id));
    }

    /**
     * 按统计日期与环境/浏览器维度查找日统计
     *
     * @param statDate    统计日期
     * @param envId       执行环境 ID，0 表示未指定
     * @param browserType 浏览器类型
     * @return 日统计聚合根，未找到返回 null
     */
    @Override
    public QualityDailyStats findByDimension(LocalDate statDate, Long envId, String browserType) {
        return qualityDailyStatsMapper.selectOne(new LambdaQueryWrapper<QualityDailyStats>()
                .eq(QualityDailyStats::getStatDate, statDate)
                .eq(QualityDailyStats::getEnvId, envId)
                .eq(QualityDailyStats::getBrowserType, browserType)
                .last(LIMIT_ONE));
    }
}
