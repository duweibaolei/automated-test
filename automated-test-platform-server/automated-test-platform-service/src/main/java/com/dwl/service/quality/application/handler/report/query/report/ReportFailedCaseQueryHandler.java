package com.dwl.service.quality.application.handler.report.query.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.quality.mapper.AiRootCauseMapper;
import com.dwl.dao.quality.mapper.ManualFailureMarkMapper;
import com.dwl.dao.quality.mapper.ReportExecutionRelationMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.execution.support.ExecutionAttemptSupport;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.entity.AiRootCause;
import com.dwl.model.domain.quality.entity.ManualFailureMark;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import com.dwl.model.domain.quality.port.FailedCaseSnapshot;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.model.domain.quality.port.TaskExecutionSnapshot;
import com.dwl.service.quality.application.assembler.ReportVoAssembler;
import com.dwl.service.quality.application.vo.FailedCaseVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.FAILED_EXECUTION_STATUSES;

/**
 * 报告失败用例查询处理器
 * <p>
 * 先按报告取执行关联，再经数据源端口取 failed/error 执行记录与用例展示字段
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportFailedCaseQueryHandler {

    /** 协作依赖：{@link TestReportMapper} */
    private final TestReportMapper testReportMapper;
    /** 协作依赖：{@link ReportExecutionRelationMapper} */
    private final ReportExecutionRelationMapper reportExecutionRelationMapper;
    /** 协作依赖：{@link ReportSourcePort} */
    private final ReportSourcePort reportSourcePort;
    /** 协作依赖：{@link ManualFailureMarkMapper} */
    private final ManualFailureMarkMapper manualFailureMarkMapper;
    /** 协作依赖：{@link AiRootCauseMapper} */
    private final AiRootCauseMapper aiRootCauseMapper;

    /**
     * 处理报告失败用例查询
     *
     * @param reportId 报告 ID
     * @return 失败用例列表
     */
    public List<FailedCaseVO> handle(Long reportId) {
        TestReport report = testReportMapper.selectById(reportId);
        if (Objects.isNull(report)) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        List<Long> executionIds = reportExecutionRelationMapper.selectList(
                        new LambdaQueryWrapper<ReportExecutionRelation>()
                                .eq(ReportExecutionRelation::getReportId, reportId)
                                .orderByAsc(ReportExecutionRelation::getId))
                .stream()
                .map(ReportExecutionRelation::getExecutionId)
                .toList();
        if (executionIds.isEmpty()) {
            return List.of();
        }
        Set<Long> reportExecutionIds = new HashSet<>(executionIds);
        /* 执行关联保留全部尝试明细用于审计；必须先在全部尝试中选出每用例最终执行，再过滤失败状态，
         * 否则「先失败、重试通过」的历史失败会因最终通过记录未进入失败集合而被误展示 */
        List<Long> failedExecutionIds = ExecutionAttemptSupport.latestPerCase(
                        reportSourcePort.findTaskExecutions(report.getTaskId(), report.getAttemptNo())
                                .stream()
                                .filter(execution -> reportExecutionIds.contains(execution.executionId()))
                                .toList(),
                        execution -> Objects.isNull(execution.caseId())
                                ? execution.executionId() : execution.caseId(),
                        execution -> ExecutionAttemptSupport.retryIndexOf(execution.retryIndex()))
                .stream()
                .filter(execution -> FAILED_EXECUTION_STATUSES.contains(execution.status()))
                .map(TaskExecutionSnapshot::executionId)
                .toList();
        if (failedExecutionIds.isEmpty()) {
            return List.of();
        }
        List<FailedCaseSnapshot> snapshots = reportSourcePort.findFailedCases(failedExecutionIds);
        Map<Long, ManualFailureMark> markMap = manualFailureMarkMapper.selectList(
                        new LambdaQueryWrapper<ManualFailureMark>()
                                .in(ManualFailureMark::getExecutionId, failedExecutionIds))
                .stream()
                .collect(Collectors.toMap(ManualFailureMark::getExecutionId, Function.identity(),
                        (existing, ignored) -> existing));
        Map<Long, AiRootCause> rootCauseMap = aiRootCauseMapper.selectList(
                        new LambdaQueryWrapper<AiRootCause>()
                                .in(AiRootCause::getExecutionId, failedExecutionIds)
                                .orderByDesc(AiRootCause::getId))
                .stream()
                .collect(Collectors.toMap(AiRootCause::getExecutionId, Function.identity(),
                        (existing, ignored) -> existing));
        return snapshots.stream().map(snapshot -> {
            ManualFailureMark mark = markMap.get(snapshot.executionId());
            AiRootCause rootCause = rootCauseMap.get(snapshot.executionId());
            return ReportVoAssembler.toVO(snapshot,
                    Objects.isNull(mark) ? null : mark.getFailureReason(),
                    Objects.isNull(mark) ? null : mark.getDescription(),
                    Objects.isNull(rootCause) ? null : rootCause.getPossibleCause(),
                    Objects.isNull(rootCause) ? null : rootCause.getConfidence());
        }).toList();
    }
}
