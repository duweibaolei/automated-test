package com.dwl.dao.quality.infrastructure.acl;

import com.dwl.dao.quality.infrastructure.acl.source.DailyQualityStatisticsReader;
import com.dwl.dao.quality.infrastructure.acl.source.ExecutionSourceReader;
import com.dwl.dao.quality.infrastructure.acl.source.LinkSourceReader;
import com.dwl.dao.quality.infrastructure.acl.source.QualitySourceReader;
import com.dwl.model.domain.quality.port.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 报告数据源 ACL
 * <p>
 * 实现质量报表域定义的 ReportSourcePort，按执行、链路、缺陷与日统计四类读取器组装报告所需快照；
 * 跨域只读集中在 ACL 层，质量域不直接引用其他域 Mapper。
 *
 * @Author ByDWL
 */
@Schema(description = """
        报告数据源 ACL
        
        实现质量报表域定义的 ReportSourcePort，按执行、链路、缺陷与日统计四类读取器组装报告所需快照；
        跨域只读集中在 ACL 层，质量域不直接引用其他域 Mapper。
        """)
@Repository
@RequiredArgsConstructor
public class ReportSourceAcl implements ReportSourcePort {

    private final ExecutionSourceReader executionSourceReader;
    private final LinkSourceReader linkSourceReader;
    private final QualitySourceReader qualitySourceReader;
    private final DailyQualityStatisticsReader dailyQualityStatisticsReader;

    @Override
    public List<TaskExecutionSnapshot> findTaskExecutions(Long taskId, Integer attemptNo) {
        return executionSourceReader.findTaskExecutions(taskId, attemptNo);
    }

    @Override
    public List<FailedCaseSnapshot> findFailedCases(Collection<Long> executionIds) {
        return executionSourceReader.findFailedCases(executionIds);
    }

    @Override
    public Map<Long, String> findTaskNames(Collection<Long> taskIds) {
        return executionSourceReader.findTaskNames(taskIds);
    }

    @Override
    public Map<Long, String> findCaseNos(Collection<Long> caseIds) {
        return executionSourceReader.findCaseNos(caseIds);
    }

    @Override
    public ExecutionAnalysisSnapshot findExecutionAnalysisContext(Long executionId) {
        return executionSourceReader.findExecutionAnalysisContext(executionId);
    }

    @Override
    public List<ExecutionQualitySnapshot> findExecutionQuality(Collection<Long> executionIds) {
        return executionSourceReader.findExecutionQuality(executionIds);
    }

    @Override
    public Long findTaskAnalysisId(Long taskId) {
        return executionSourceReader.findTaskAnalysisId(taskId);
    }

    @Override
    public List<LinkNodeTargetSnapshot> findLinkNodeTargets(Collection<Long> caseIds) {
        return linkSourceReader.findLinkNodeTargets(caseIds);
    }

    @Override
    public List<ExecutionQualitySnapshot> findAnalysisExecutions(Long analysisId) {
        return executionSourceReader.findAnalysisExecutions(analysisId);
    }

    @Override
    public List<DefectBriefSnapshot> findDefectsByExecutionIds(Collection<Long> executionIds) {
        return qualitySourceReader.findDefectsByExecutionIds(executionIds);
    }

    @Override
    public AnalysisBriefSnapshot findAnalysisBrief(Long analysisId) {
        return qualitySourceReader.findAnalysisBrief(analysisId);
    }

    @Override
    public List<CaseBriefSnapshot> findCaseBriefs(Collection<Long> caseIds) {
        return executionSourceReader.findCaseBriefs(caseIds);
    }

    @Override
    public List<DailyQualitySnapshot> loadDailyStatistics(LocalDate statDate) {
        return dailyQualityStatisticsReader.loadDailyStatistics(statDate);
    }
}
