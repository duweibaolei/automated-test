package com.dwl.dao.quality.infrastructure.acl;

import com.dwl.dao.quality.infrastructure.acl.source.DailyQualityStatisticsReader;
import com.dwl.dao.quality.infrastructure.acl.source.ExecutionSourceReader;
import com.dwl.dao.quality.infrastructure.acl.source.LinkSourceReader;
import com.dwl.dao.quality.infrastructure.acl.source.QualitySourceReader;
import com.dwl.model.domain.quality.port.*;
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
@Repository
@RequiredArgsConstructor
public class ReportSourceAcl implements ReportSourcePort {

    /** 协作依赖：{@link ExecutionSourceReader} */
    private final ExecutionSourceReader executionSourceReader;
    /** 协作依赖：{@link LinkSourceReader} */
    private final LinkSourceReader linkSourceReader;
    /** 协作依赖：{@link QualitySourceReader} */
    private final QualitySourceReader qualitySourceReader;
    /** 协作依赖：{@link DailyQualityStatisticsReader} */
    private final DailyQualityStatisticsReader dailyQualityStatisticsReader;

    /**
     * 查询任务指定执行次数下的执行记录快照
     *
     * @param taskId    任务 ID
     * @param attemptNo 执行次数
     * @return 执行记录快照列表
     */
    @Override
    public List<TaskExecutionSnapshot> findTaskExecutions(Long taskId, Integer attemptNo) {
        return executionSourceReader.findTaskExecutions(taskId, attemptNo);
    }

    /**
     * 查询失败用例快照
     *
     * @param executionIds 执行记录 ID 集合
     * @return 失败用例快照列表
     */
    @Override
    public List<FailedCaseSnapshot> findFailedCases(Collection<Long> executionIds) {
        return executionSourceReader.findFailedCases(executionIds);
    }

    /**
     * 查询任务名称
     *
     * @param taskIds 任务 ID 集合
     * @return 任务 ID 到名称的映射
     */
    @Override
    public Map<Long, String> findTaskNames(Collection<Long> taskIds) {
        return executionSourceReader.findTaskNames(taskIds);
    }

    /**
     * 查询用例编号
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到编号的映射
     */
    @Override
    public Map<Long, String> findCaseNos(Collection<Long> caseIds) {
        return executionSourceReader.findCaseNos(caseIds);
    }

    /**
     * 查询执行记录的分析上下文
     *
     * @param executionId 执行记录 ID
     * @return 分析上下文，执行记录不存在返回 null
     */
    @Override
    public ExecutionAnalysisSnapshot findExecutionAnalysisContext(Long executionId) {
        return executionSourceReader.findExecutionAnalysisContext(executionId);
    }

    /**
     * 查询执行记录质量快照
     *
     * @param executionIds 执行记录 ID 集合
     * @return 执行质量快照列表
     */
    @Override
    public List<ExecutionQualitySnapshot> findExecutionQuality(Collection<Long> executionIds) {
        return executionSourceReader.findExecutionQuality(executionIds);
    }

    /**
     * 查询任务关联的变更分析 ID
     *
     * @param taskId 任务 ID
     * @return 变更分析 ID，未关联返回 null
     */
    @Override
    public Long findTaskAnalysisId(Long taskId) {
        return executionSourceReader.findTaskAnalysisId(taskId);
    }

    /**
     * 查询覆盖链路的节点目标
     *
     * @param caseIds 用例 ID 集合
     * @return 节点目标快照列表
     */
    @Override
    public List<LinkNodeTargetSnapshot> findLinkNodeTargets(Collection<Long> caseIds) {
        return linkSourceReader.findLinkNodeTargets(caseIds);
    }

    /**
     * 查询变更分析下全部任务的执行质量快照
     *
     * @param analysisId 变更分析 ID
     * @return 执行质量快照列表
     */
    @Override
    public List<ExecutionQualitySnapshot> findAnalysisExecutions(Long analysisId) {
        return executionSourceReader.findAnalysisExecutions(analysisId);
    }

    /**
     * 查询执行记录关联的缺陷
     *
     * @param executionIds 执行记录 ID 集合
     * @return 缺陷简要快照列表
     */
    @Override
    public List<DefectBriefSnapshot> findDefectsByExecutionIds(Collection<Long> executionIds) {
        return qualitySourceReader.findDefectsByExecutionIds(executionIds);
    }

    /**
     * 查询变更分析简要信息
     *
     * @param analysisId 变更分析 ID
     * @return 分析简要快照，不存在返回 null
     */
    @Override
    public AnalysisBriefSnapshot findAnalysisBrief(Long analysisId) {
        return qualitySourceReader.findAnalysisBrief(analysisId);
    }

    /**
     * 查询用例简要信息
     *
     * @param caseIds 用例 ID 集合
     * @return 用例简要快照列表
     */
    @Override
    public List<CaseBriefSnapshot> findCaseBriefs(Collection<Long> caseIds) {
        return executionSourceReader.findCaseBriefs(caseIds);
    }

    /**
     * 按任务结束时间归日加载质量日统计快照
     *
     * @param statDate 统计日期
     * @return 各维度的质量日统计快照
     */
    @Override
    public List<DailyQualitySnapshot> loadDailyStatistics(LocalDate statDate) {
        return dailyQualityStatisticsReader.loadDailyStatistics(statDate);
    }
}