package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.code_analysis.ChangeAnalysisStatus;
import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.service.code_analysis.application.query.ChangeAnalysisStatisticsQuery;
import com.dwl.service.code_analysis.application.vo.ChangeAnalysisStatisticsVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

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
@Schema(description = """
        变更分析统计概览查询处理器
        
        CQRS 读操作处理器，使用一次总数查询加三次分组查询完成统计，避免按状态、风险、来源逐项 count；风险等级按生效等级COALESCE(risk_level_manual，risk_level) 统计
        """)
public class ChangeAnalysisStatisticsQueryHandler {

    /**
     * 生效风险等级表达式
     *
     */
    private static final String EFFECTIVE_RISK_EXPRESSION =
            "CASE WHEN risk_level_manual IS NOT NULL AND risk_level_manual <> '' "
                    + "THEN risk_level_manual ELSE risk_level END";

    /**
     * 分组计数字段别名
     *
     */
    private static final String COUNT_ALIAS = "COUNT(*) AS cnt";

    /**
     * 生效风险等级分组列别名
     * <p>
     * MySQL 对未起别名的表达式列返回表达式原文作为列名，按固定键取值会全部取空，
     * 因此分组表达式必须显式起别名，并用同一别名作为结果键
     */
    private static final String EFFECTIVE_RISK_ALIAS = "effective_risk";

    /**
     * 分组计数字段键
     *
     */
    private static final String COUNT_KEY = "cnt";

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
                EFFECTIVE_RISK_EXPRESSION + " AS " + EFFECTIVE_RISK_ALIAS,
                EFFECTIVE_RISK_EXPRESSION, EFFECTIVE_RISK_ALIAS);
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
                .select(selectExpression, COUNT_ALIAS)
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
            counts.merge(String.valueOf(key).toLowerCase(Locale.ROOT), rowToLong(row.get(COUNT_KEY)), Long::sum);
        }
        return counts;
    }
}
