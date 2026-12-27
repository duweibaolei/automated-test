package com.dwl.service.quality.application.handler.rootcause;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.quality.mapper.AiRootCauseMapper;
import com.dwl.dao.quality.mapper.ReportExecutionRelationMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.entity.AiRootCause;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import com.dwl.model.domain.quality.port.ExecutionAnalysisSnapshot;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.service.quality.application.command.AnalyzeRootCauseCommand;
import com.dwl.service.quality.application.port.RootCauseAnalysisPort;
import com.dwl.service.quality.application.port.dto.RootCauseAnalysisRequest;
import com.dwl.service.quality.application.port.dto.RootCauseAnalysisResult;
import com.dwl.service.quality.application.vo.RootCauseVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.common.DaoConstant.LIMIT_ONE;
import static com.dwl.common.constant.quality.QualityConstant.ROOT_CAUSE_MAX_CONFIDENCE;
import static com.dwl.common.constant.quality.QualityConstant.ROOT_CAUSE_SUGGESTION_JOINER;

/**
 * AI 根因分析命令处理器
 * <p>
 * 流程：校验报告与执行关联 -> 读取失败上下文 -> 调用 AI -> 按执行记录落库；
 * AI 异常保留 5002/5003/5004 语义且不写库，不降级也不伪造结果
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyzeRootCauseCommandHandler {

    /** 协作依赖：{@link TestReportMapper} */
    private final TestReportMapper testReportMapper;
    /** 协作依赖：{@link ReportExecutionRelationMapper} */
    private final ReportExecutionRelationMapper reportExecutionRelationMapper;
    /** 协作依赖：{@link ReportSourcePort} */
    private final ReportSourcePort reportSourcePort;
    /** 协作依赖：{@link RootCauseAnalysisPort} */
    private final RootCauseAnalysisPort rootCauseAnalysisPort;
    /** 协作依赖：{@link AiRootCauseMapper} */
    private final AiRootCauseMapper aiRootCauseMapper;

    /**
     * 处理 AI 根因分析命令
     *
     * @param command AI 根因分析命令
     * @return 分析结果
     */
    @Transactional(rollbackFor = Exception.class)
    public RootCauseVO handle(AnalyzeRootCauseCommand command) {
        if (Objects.isNull(testReportMapper.selectById(command.getReportId()))) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        boolean inReport = reportExecutionRelationMapper.exists(
                new LambdaQueryWrapper<ReportExecutionRelation>()
                        .eq(ReportExecutionRelation::getReportId, command.getReportId())
                        .eq(ReportExecutionRelation::getExecutionId, command.getExecutionId()));
        if (!inReport) {
            throw new BusinessException(ErrorCode.REPORT_EXECUTION_NOT_FOUND);
        }

        ExecutionAnalysisSnapshot context =
                reportSourcePort.findExecutionAnalysisContext(command.getExecutionId());
        if (Objects.isNull(context) || !StringUtils.isNotNull(context.errorMessage())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该执行记录无错误信息，无法分析");
        }

        RootCauseAnalysisResult result = rootCauseAnalysisPort.analyze(new RootCauseAnalysisRequest(
                context.caseName(), context.errorMessage(), context.executionLog(), context.taskId()));
        int confidence = (int) Math.round(result.confidence() * ROOT_CAUSE_MAX_CONFIDENCE);
        confidence = Math.max(0, Math.min(ROOT_CAUSE_MAX_CONFIDENCE, confidence));
        String fixSuggestion = joinSuggestions(result.suggestions());

        AiRootCause analysis = aiRootCauseMapper.selectOne(new LambdaQueryWrapper<AiRootCause>()
                .eq(AiRootCause::getExecutionId, command.getExecutionId())
                .last(LIMIT_ONE));
        if (Objects.nonNull(analysis)) {
            analysis.setReportId(command.getReportId());
            analysis.setPossibleCause(result.possibleCause());
            analysis.setConfidence(confidence);
            analysis.setFixSuggestion(fixSuggestion);
            analysis.setAnalyzedAt(LocalDateTime.now());
            aiRootCauseMapper.updateById(analysis);
        } else {
            Long deletedId = aiRootCauseMapper.selectAnyIdByExecutionId(command.getExecutionId());
            if (Objects.nonNull(deletedId)) {
                aiRootCauseMapper.reviveAndUpdateById(deletedId, command.getReportId(),
                        result.possibleCause(), confidence, fixSuggestion, null);
                analysis = aiRootCauseMapper.selectById(deletedId);
            } else {
                analysis = AiRootCause.create(command.getExecutionId(), command.getReportId(),
                        result.possibleCause(), confidence, fixSuggestion, null);
                aiRootCauseMapper.insert(analysis);
            }
        }
        log.info("根因分析已完成：reportId={}，executionId={}，confidence={}",
                command.getReportId(), command.getExecutionId(), confidence);
        return toVO(analysis, command);
    }

    /**
     * 拼接修复建议
     *
     * @param suggestions 建议列表
     * @return 拼接后的建议，无建议返回 null
     */
    private String joinSuggestions(List<String> suggestions) {
        if (Objects.isNull(suggestions) || suggestions.isEmpty()) {
            return null;
        }
        return String.join(ROOT_CAUSE_SUGGESTION_JOINER, suggestions);
    }

    /**
     * 分析结果转视图对象
     *
     * @param analysis 分析实体
     * @param command  命令
     * @return 视图对象
     */
    private RootCauseVO toVO(AiRootCause analysis, AnalyzeRootCauseCommand command) {
        return BeanCopyUtils.copy(analysis, RootCauseVO.class, (source, target) -> {
            target.set(AiRootCause::getExecutionId, command.getExecutionId());
            target.set(AiRootCause::getReportId, command.getReportId());
        });
    }
}
