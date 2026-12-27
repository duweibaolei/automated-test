package com.dwl.dao.code_analysis.infrastructure.acl;

import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.test_management.port.AnalysisRiskQueryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * 变更分析风险等级查询防腐层
 * <p>
 * 实现测试管理域声明的读取端口，人工调整的风险等级优先，未调整时返回 AI 评估值；
 * 只做读取与字段选择，不修改代码分析域数据
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalysisRiskQueryAcl implements AnalysisRiskQueryPort {

    /** 协作依赖：{@link ChangeAnalysisMapper} */
    private final ChangeAnalysisMapper changeAnalysisMapper;

    /**
     * 查询分析生效的风险等级
     *
     * @param analysisId 分析 ID
     * @return 风险等级编码，分析不存在或未评估时返回空
     */
    @Override
    public Optional<String> findEffectiveRiskLevel(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return Optional.empty();
        }
        ChangeAnalysis analysis = changeAnalysisMapper.selectById(analysisId);
        if (Objects.isNull(analysis)) {
            return Optional.empty();
        }
        String effective = StringUtils.isNotNull(analysis.getRiskLevelManual())
                ? analysis.getRiskLevelManual() : analysis.getRiskLevel();
        return StringUtils.isNotNull(effective) ? Optional.of(effective) : Optional.empty();
    }
}
