package com.dwl.service.quality.application.handler.report.stats;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.dao.quality.mapper.ChangeCaseQualityStatMapper;
import com.dwl.dao.quality.mapper.LinkNodeQualityStatMapper;
import com.dwl.dao.quality.mapper.LinkQualityStatMapper;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.entity.ChangeCaseQualityStat;
import com.dwl.model.domain.quality.entity.LinkNodeQualityStat;
import com.dwl.model.domain.quality.entity.LinkQualityStat;
import com.dwl.model.domain.quality.port.*;
import com.dwl.service.quality.application.support.PassRateCalculator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * 质量下钻快照投影
 * <p>
 * 在报告生成后把链路级、节点级与变更用例级指标写入质量域自己的统计表，查询时直接读取，
 * 不从执行结果临时计算；统计失败只记录日志，不影响报告生成主流程
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        质量下钻快照投影
        
        在报告生成后把链路级、节点级与变更用例级指标写入质量域自己的统计表，查询时直接读取，不从执行结果临时计算；统计失败只记录日志，不影响报告生成主流程
        """)
public class DrilldownSnapshotProjection {

    /** 协作依赖：{@link ReportSourcePort} */
    private final ReportSourcePort reportSourcePort;
    /** 协作依赖：{@link LinkQualityStatMapper} */
    private final LinkQualityStatMapper linkQualityStatMapper;
    /** 协作依赖：{@link LinkNodeQualityStatMapper} */
    private final LinkNodeQualityStatMapper linkNodeQualityStatMapper;
    /** 协作依赖：{@link ChangeCaseQualityStatMapper} */
    private final ChangeCaseQualityStatMapper changeCaseQualityStatMapper;

    /**
     * 采集下钻快照
     *
     * @param report       已生成的报告
     * @param executionIds 报告关联的执行记录 ID
     */
    public void capture(TestReport report, List<Long> executionIds) {
        try {
            captureLink(report, executionIds);
        } catch (Exception exception) {
            log.error("采集链路下钻快照失败：reportId={}", report.getId(), exception);
        }
        try {
            captureChange(report);
        } catch (Exception exception) {
            log.error("采集变更下钻快照失败：reportId={}", report.getId(), exception);
        }
    }

    /**
     * 采集链路级与节点级统计
     *
     * @param report       报告
     * @param executionIds 执行记录 ID
     */
    private void captureLink(TestReport report, List<Long> executionIds) {
        List<ExecutionQualitySnapshot> executions = reportSourcePort.findExecutionQuality(executionIds);
        if (executions.isEmpty()) {
            return;
        }
        Map<Long, List<ExecutionQualitySnapshot>> executionsByCase = groupByCase(executions);
        List<LinkNodeTargetSnapshot> targets =
                reportSourcePort.findLinkNodeTargets(executionsByCase.keySet());
        if (targets.isEmpty()) {
            return;
        }
        Map<Long, NodeAggregate> nodeAggregates = new LinkedHashMap<>();
        Map<Long, LinkAggregate> linkAggregates = new LinkedHashMap<>();
        for (LinkNodeTargetSnapshot target : targets) {
            nodeAggregates.computeIfAbsent(target.nodeId(), key -> new NodeAggregate(target))
                    .caseIds.add(target.caseId());
            linkAggregates.computeIfAbsent(target.linkId(), key -> new LinkAggregate(target))
                    .caseIds.add(target.caseId());
        }
        LocalDate statDate = LocalDate.now();
        for (NodeAggregate aggregate : nodeAggregates.values()) {
            AggregateStats stats = aggregate(aggregate.caseIds, executionsByCase);
            LinkNodeTargetSnapshot target = aggregate.target;
            linkNodeQualityStatMapper.upsert(LinkNodeQualityStat.builder()
                    .id(IdWorker.getId())
                    .linkId(target.linkId()).linkNodeId(target.nodeId())
                    .nodeOrder(target.nodeOrder()).nodeType(target.nodeType())
                    .nodeName(target.nodeName()).reportId(report.getId())
                    .executedCases(stats.executed()).passedCases(stats.passed())
                    .failedCases(stats.failed()).passRate(stats.passRate())
                    .avgDurationMs(stats.avgDurationMs()).statDate(statDate)
                    .build());
        }
        for (LinkAggregate aggregate : linkAggregates.values()) {
            AggregateStats stats = aggregate(aggregate.caseIds, executionsByCase);
            LinkNodeTargetSnapshot target = aggregate.target;
            linkQualityStatMapper.upsert(LinkQualityStat.builder()
                    .id(IdWorker.getId())
                    .linkId(target.linkId()).linkNo(target.linkNo()).linkName(target.linkName())
                    .reportId(report.getId()).taskId(report.getTaskId())
                    .executedCases(stats.executed()).failedCases(stats.failed())
                    .passRate(stats.passRate()).avgDurationMs(stats.avgDurationMs())
                    .statDate(statDate)
                    .build());
        }
    }

    /**
     * 采集变更用例级统计
     *
     * @param report 报告
     */
    private void captureChange(TestReport report) {
        Long analysisId = reportSourcePort.findTaskAnalysisId(report.getTaskId());
        if (Objects.isNull(analysisId)) {
            return;
        }
        List<ExecutionQualitySnapshot> executions = reportSourcePort.findAnalysisExecutions(analysisId);
        if (executions.isEmpty()) {
            return;
        }
        Map<Long, List<ExecutionQualitySnapshot>> executionsByCase = groupByCase(executions);
        Map<Long, Integer> defectByCase = loadDefectCountsByCase(executions);
        Map<Long, CaseBriefSnapshot> caseBriefs = loadCaseBriefs(executionsByCase.keySet());
        AnalysisBriefSnapshot analysisBrief = reportSourcePort.findAnalysisBrief(analysisId);
        if (Objects.nonNull(analysisBrief)) {
            log.debug("正在采集变更质量：analysisNo={}", analysisBrief.analysisNo());
        }
        LocalDate statDate = LocalDate.now();
        for (Map.Entry<Long, List<ExecutionQualitySnapshot>> entry : executionsByCase.entrySet()) {
            AggregateStats stats = aggregate(List.of(entry.getKey()), executionsByCase);
            CaseBriefSnapshot brief = caseBriefs.get(entry.getKey());
            changeCaseQualityStatMapper.upsert(ChangeCaseQualityStat.builder()
                    .id(IdWorker.getId())
                    .analysisId(analysisId).caseId(entry.getKey())
                    .caseNo(Objects.isNull(brief) ? null : brief.caseNo())
                    .caseName(Objects.isNull(brief) ? null : brief.caseName())
                    .reportId(report.getId()).executionCount(stats.executed())
                    .passedCount(stats.passed()).failedCount(stats.failed())
                    .passRate(stats.passRate())
                    .defectCount(defectByCase.getOrDefault(entry.getKey(), 0))
                    .statDate(statDate)
                    .build());
        }
    }

    /**
     * 按用例分组执行记录
     *
     * @param executions 执行记录
     * @return 用例 ID 到执行记录的映射
     */
    private Map<Long, List<ExecutionQualitySnapshot>> groupByCase(
            Collection<ExecutionQualitySnapshot> executions) {
        Map<Long, List<ExecutionQualitySnapshot>> grouped = new LinkedHashMap<>();
        for (ExecutionQualitySnapshot execution : executions) {
            if (Objects.nonNull(execution.caseId())) {
                grouped.computeIfAbsent(execution.caseId(), key -> new ArrayList<>()).add(execution);
            }
        }
        return grouped;
    }

    /**
     * 按用例统计关联缺陷数量
     *
     * @param executions 执行记录
     * @return 用例 ID 到缺陷数量的映射
     */
    private Map<Long, Integer> loadDefectCountsByCase(List<ExecutionQualitySnapshot> executions) {
        Map<Long, Long> caseByExecution = new HashMap<>();
        for (ExecutionQualitySnapshot execution : executions) {
            if (Objects.nonNull(execution.executionId()) && Objects.nonNull(execution.caseId())) {
                caseByExecution.put(execution.executionId(), execution.caseId());
            }
        }
        Map<Long, Integer> defectByCase = new HashMap<>();
        List<DefectBriefSnapshot> defects = reportSourcePort.findDefectsByExecutionIds(
                new ArrayList<>(caseByExecution.keySet()));
        for (DefectBriefSnapshot defect : defects) {
            Long caseId = Objects.nonNull(defect.caseId()) ? defect.caseId()
                    : caseByExecution.get(defect.executionId());
            if (Objects.nonNull(caseId)) {
                defectByCase.merge(caseId, 1, Integer::sum);
            }
        }
        return defectByCase;
    }

    /**
     * 加载用例简要信息映射
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到简要信息的映射
     */
    private Map<Long, CaseBriefSnapshot> loadCaseBriefs(Collection<Long> caseIds) {
        Map<Long, CaseBriefSnapshot> caseBriefs = new HashMap<>();
        for (CaseBriefSnapshot brief : reportSourcePort.findCaseBriefs(caseIds)) {
            caseBriefs.put(brief.caseId(), brief);
        }
        return caseBriefs;
    }

    /**
     * 聚合执行指标
     *
     * @param caseIds          用例 ID 集合
     * @param executionsByCase 执行记录分组
     * @return 聚合结果
     */
    private AggregateStats aggregate(Collection<Long> caseIds,
                                     Map<Long, List<ExecutionQualitySnapshot>> executionsByCase) {
        Map<Long, ExecutionQualitySnapshot> distinct = new LinkedHashMap<>();
        for (Long caseId : caseIds) {
            for (ExecutionQualitySnapshot execution : executionsByCase.getOrDefault(caseId, List.of())) {
                distinct.putIfAbsent(execution.executionId(), execution);
            }
        }
        int passed = 0;
        int failed = 0;
        long totalDuration = 0L;
        for (ExecutionQualitySnapshot execution : distinct.values()) {
            if (ExecutionTaskStatus.PASSED.getCode().equals(execution.status())) {
                passed++;
            } else if (ExecutionTaskStatus.FAILED.getCode().equals(execution.status())
                    || ExecutionTaskStatus.ERROR.getCode().equals(execution.status())) {
                failed++;
            }
            if (Objects.nonNull(execution.durationMs())) {
                totalDuration += execution.durationMs();
            }
        }
        int executed = distinct.size();
        long avgDuration = executed == 0 ? 0L : totalDuration / executed;
        return new AggregateStats(executed, passed, failed,
                PassRateCalculator.percentage(passed, executed), avgDuration);
    }

    /**
     * 聚合指标
     *
     * @param executed      执行数
     * @param passed        通过数
     * @param failed        失败数
     * @param passRate      通过率
     * @param avgDurationMs 平均耗时
     */
    private record AggregateStats(int executed, int passed, int failed,
                                  BigDecimal passRate, long avgDurationMs) {
    }

    /**
     * 节点聚合中间对象
     */
    private static final class NodeAggregate {

        private final LinkNodeTargetSnapshot target;
        private final Set<Long> caseIds = new HashSet<>();

        private NodeAggregate(LinkNodeTargetSnapshot target) {
            this.target = target;
        }
    }

    /**
     * 链路聚合中间对象
     */
    private static final class LinkAggregate {

        private final LinkNodeTargetSnapshot target;
        private final Set<Long> caseIds = new HashSet<>();

        private LinkAggregate(LinkNodeTargetSnapshot target) {
            this.target = target;
        }
    }
}
