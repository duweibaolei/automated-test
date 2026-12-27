package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.service.code_analysis.application.query.ChangeAnalysisStatisticsQuery;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisStatisticsVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.dwl.service.code_analysis.application.handler.changeanalysis.query.analysis.ChangeAnalysisStatisticsQueryHandler;

/**
 * 变更分析统计概览查询处理器测试
 * <p>
 * 风险等级按生效等级 COALESCE(risk_level_manual, risk_level) 分组统计；
 * MySQL 对未起别名的表达式列返回表达式原文作为列名，取值必须靠显式别名，
 * 否则高/中/低风险计数恒为 0。
 *
 * @Author ByDWL
 */
class ChangeAnalysisStatisticsQueryHandlerTest {

    private final ChangeAnalysisMapper changeAnalysisMapper = mock(ChangeAnalysisMapper.class);

    private final ChangeAnalysisStatisticsQueryHandler handler =
            new ChangeAnalysisStatisticsQueryHandler(changeAnalysisMapper);

    /**
     * 风险分布应按生效等级别名取到分组计数
     */
    @Test
    void shouldGroupEffectiveRiskByAlias() {
        when(changeAnalysisMapper.selectCount(any())).thenReturn(12L);
        when(changeAnalysisMapper.selectMaps(any())).thenReturn(
                List.of(Map.of("status", "completed", "cnt", 5L)),
                List.of(Map.of("effective_risk", "high", "cnt", 3L),
                        Map.of("effective_risk", "low", "cnt", 2L)),
                List.of(Map.of("trigger_source", "auto", "cnt", 4L)));

        ChangeAnalysisStatisticsVO statistics = handler.handle(ChangeAnalysisStatisticsQuery.builder().build());

        assertThat(statistics.getTotal()).isEqualTo(12L);
        assertThat(statistics.getCompleted()).isEqualTo(5L);
        assertThat(statistics.getHighRisk()).isEqualTo(3L);
        assertThat(statistics.getLowRisk()).isEqualTo(2L);
        assertThat(statistics.getAutoTriggered()).isEqualTo(4L);
        assertThat(riskGroupSelect()).as("生效风险等级分组必须带显式别名").contains("AS effective_risk");
    }

    /**
     * 取出风险分组查询的选择列
     *
     * @return 选择列 SQL
     */
    private String riskGroupSelect() {
        ArgumentCaptor<Wrapper> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(changeAnalysisMapper, times(3)).selectMaps(captor.capture());
        return String.valueOf(captor.getAllValues().get(1).getSqlSelect());
    }
}
