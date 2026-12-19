package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.port.AffectedCaseQueryPort;
import com.dwl.model.domain.code_analysis.port.AffectedCaseStatistics;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.model.domain.code_analysis.valueobject.RiskAssessment;
import com.dwl.service.code_analysis.application.command.AdjustRiskLevelCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.ANALYSIS_ID_REQUIRED_MESSAGE;

/**
 * 调整风险等级命令处理器
 * <p>
 * 应用层写操作处理器，流程：加载聚合根 -> 聚合根校验并调整风险等级 -> 按新等级重算风险分数
 * -> 仓储保存
 * 人工调整后重算而非保留原分数：风险分数以生效风险等级为基础分，保留原分数会让「高风险」
 * 配上低风险分数，库内字段互相矛盾；重算后分数与等级始终同源
 * 风险等级合法性由聚合根保证，Handler 只做编排，不直接操作 Mapper
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        调整风险等级命令处理器
        
        应用层写操作处理器，流程：加载聚合根 -> 聚合根校验并调整风险等级 -> 按新等级重算风险分数-> 仓储保存人工调整后重算而非保留原分数：风险分数以生效风险等级为基础分，保留原分数会让「高风险」配上低风险分数，库内字段互相矛盾；重算后分数与等级始终同源风险等级合法性由聚合根保证，Handler 只做编排，不直接操作 Mapper
        """)
public class AdjustRiskLevelCommandHandler {

    private final ChangeAnalysisRepository changeAnalysisRepository;
    private final AffectedCaseQueryPort affectedCaseQueryPort;

    /**
     * 处理调整风险等级命令
     *
     * @param command 调整风险等级命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(AdjustRiskLevelCommand command) {
        if (Objects.isNull(command.getAnalysisId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, ANALYSIS_ID_REQUIRED_MESSAGE);
        }

        // 1. 加载聚合根
        ChangeAnalysis changeAnalysis = changeAnalysisRepository.findById(command.getAnalysisId());
        if (Objects.isNull(changeAnalysis)) {
            throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND);
        }

        // 2. 聚合根内调整风险等级
        changeAnalysis.adjustRiskLevel(command.getRiskLevelManual(), command.getRiskAdjustReason());

        // 3. 按新的生效风险等级重算分数与因素，与等级成对写入
        int affectedScopeCount = Math.toIntExact(
                Math.min(changeAnalysisRepository.countAffectedScopes(changeAnalysis.getId()), Integer.MAX_VALUE));
        RiskAssessment assessment = RiskAssessment.assess(changeAnalysis, affectedScopeCount,
                countAffectedCases(changeAnalysis.getId()));
        changeAnalysis.applyRiskAssessment(assessment);

        // 4. 仓储保存聚合根
        changeAnalysisRepository.save(changeAnalysis);
        log.info("变更分析风险等级已调整：analysisId={}，riskLevelManual={}，riskScore={}",
                changeAnalysis.getId(), changeAnalysis.getRiskLevelManual(), changeAnalysis.getRiskScore());
    }

    /**
     * 统计受影响用例数量
     *
     * @param analysisId 分析 ID
     * @return 受影响用例数量
     */
    private int countAffectedCases(Long analysisId) {
        Map<Long, AffectedCaseStatistics> statistics =
                affectedCaseQueryPort.countByAnalysisIds(List.of(analysisId));
        if (Objects.isNull(statistics) || Objects.isNull(statistics.get(analysisId))) {
            return 0;
        }
        return statistics.get(analysisId).getTotal();
    }
}
