package com.dwl.service.quality.application.handler.report.query.quality;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.quality.mapper.QualityDailyStatsMapper;
import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import com.dwl.service.quality.application.assembler.ReportVoAssembler;
import com.dwl.service.quality.application.query.QualityTrendQuery;
import com.dwl.service.quality.application.vo.QualityTrendVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.quality.QualityConstant.TREND_MAX_DAYS;

/**
 * 质量趋势查询处理器
 * <p>
 * 读取最近 N 天的质量日统计快照，按日期升序返回；N 限制在 1-90
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QualityTrendQueryHandler {

    /** 协作依赖：{@link QualityDailyStatsMapper} */
    private final QualityDailyStatsMapper qualityDailyStatsMapper;

    /**
     * 处理质量趋势查询
     *
     * @param query 质量趋势查询
     * @return 日统计列表
     */
    public List<QualityTrendVO> handle(QualityTrendQuery query) {
        int days = query.getDays();
        if (days < 1 || days > TREND_MAX_DAYS) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "查询天数必须在 1 到 90 之间");
        }
        LocalDate startDate = LocalDate.now().minusDays(days - 1L);
        LambdaQueryWrapper<QualityDailyStats> wrapper = new LambdaQueryWrapper<QualityDailyStats>()
                .ge(QualityDailyStats::getStatDate, startDate)
                .eq(Objects.nonNull(query.getEnvId()), QualityDailyStats::getEnvId, query.getEnvId())
                .eq(StringUtils.isNotNull(query.getBrowserType()), QualityDailyStats::getBrowserType,
                        query.getBrowserType())
                .orderByAsc(QualityDailyStats::getStatDate)
                .orderByAsc(QualityDailyStats::getEnvId)
                .orderByAsc(QualityDailyStats::getBrowserType);
        List<QualityDailyStats> stats = qualityDailyStatsMapper.selectList(wrapper);
        return stats.stream().map(ReportVoAssembler::toVO).toList();
    }
}
