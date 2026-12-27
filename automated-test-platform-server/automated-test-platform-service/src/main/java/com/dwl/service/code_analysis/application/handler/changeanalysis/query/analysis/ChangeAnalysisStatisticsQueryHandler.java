package com.dwl.service.code_analysis.application.handler.changeanalysis.query.analysis;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.code_analysis.ChangeAnalysisStatus;
import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.service.code_analysis.application.query.ChangeAnalysisStatisticsQuery;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisStatisticsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.*;
import static com.dwl.common.util.number.NumberUtils.nullToZero;

/**
 * 变更分析统计概览查询处理器
 * <p>
 * CQRS 读操作处理器，使用一次总数查询加三次分组查询完成统计，
 * 避免按状态、风险、来源逐项 count；风险等级按生效等级
 * COALESCE(risk_level_manual，risk_level) 统计
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeAnalysisStatisticsQueryHandler {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;

    /**
     * 结果值转长整型
     *
     * @param value 结果值
     * @return 长整型值
     */
    private static long rowToLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    /**
     * 处理统计概览查询
     *
     * @param query 统计概览查询
     * @return 统计概览
     */
    public ChangeAnalysisStatisticsVO handle(ChangeAnalysisStatisticsQuery query) {
        Long total = changeAnalysisMapper.selectCount(buildBase(query));

        Map<String, Long> statusCounts = groupCount(query, "status", "status", "status");
        Map<String, Long> riskCounts = groupCount(query,
                STATISTICS_EFFECTIVE_RISK_EXPRESSION + " AS " + STATISTICS_EFFECTIVE_RISK_ALIAS,
                STATISTICS_EFFECTIVE_RISK_EXPRESSION, STATISTICS_EFFECTIVE_RISK_ALIAS);
        Map<String, Long> triggerCounts = groupCount(query, "trigger_source",
                "trigger_source", "trigger_source");

        return ChangeAnalysisStatisticsVO.builder()
                .total(nullToZero(total))
                .completed(statusCounts.getOrDefault(ChangeAnalysisStatus.COMPLETED.getCode(), 0L))
                .running(statusCounts.getOrDefault(ChangeAnalysisStatus.RUNNING.getCode(), 0L))
                .failed(statusCounts.getOrDefault(ChangeAnalysisStatus.FAILED.getCode(), 0L))
                .highRisk(riskCounts.getOrDefault(RiskLevel.HIGH.getCode(), 0L))
                .mediumRisk(riskCounts.getOrDefault(RiskLevel.MEDIUM.getCode(), 0L))
                .lowRisk(riskCounts.getOrDefault(RiskLevel.LOW.getCode(), 0L))
                .autoTriggered(triggerCounts.getOrDefault(SourceType.AUTO.getCode(), 0L))
                .manualTriggered(triggerCounts.getOrDefault(SourceType.MANUAL.getCode(), 0L))
                .build();
    }

    /**
     * 构建与列表一致的基础筛选条件
     *
     * @param query 统计概览查询
     * @return 查询条件
     */
    private QueryWrapper<ChangeAnalysis> buildBase(ChangeAnalysisStatisticsQuery query) {
        QueryWrapper<ChangeAnalysis> wrapper = new QueryWrapper<>();
        wrapper.eq(Objects.nonNull(query.getRepoId()), "repo_id", query.getRepoId());
        if (StringUtils.isNotNull(query.getBranch())) {
            wrapper.like("branch", query.getBranch());
        }
        if (StringUtils.isNotNull(query.getTriggerSource())) {
            wrapper.eq("trigger_source", query.getTriggerSource());
        }
        return wrapper;
    }

    /**
     * 按指定列分组统计数量
     *
     * @param query            统计概览查询
     * @param selectExpression 选择表达式
     * @param groupExpression  分组表达式
     * @param keyColumn        结果集中的分组列名
     * @return 分组值到数量的映射
     */
    private Map<String, Long> groupCount(ChangeAnalysisStatisticsQuery query, String selectExpression,
                                         String groupExpression, String keyColumn) {
        QueryWrapper<ChangeAnalysis> wrapper = buildBase(query)
                .select(selectExpression, STATISTICS_COUNT_ALIAS)
                .groupBy(groupExpression);
        List<Map<String, Object>> rows = changeAnalysisMapper.selectMaps(wrapper);
        Map<String, Long> counts = new HashMap<>();
        if (Objects.isNull(rows)) {
            return counts;
        }
        for (Map<String, Object> row : rows) {
            Object key = row.get(keyColumn);
            if (Objects.isNull(key)) {
                continue;
            }
            counts.merge(String.valueOf(key).toLowerCase(Locale.ROOT), rowToLong(row.get(STATISTICS_COUNT_KEY)), Long::sum);
        }
        return counts;
    }
}
