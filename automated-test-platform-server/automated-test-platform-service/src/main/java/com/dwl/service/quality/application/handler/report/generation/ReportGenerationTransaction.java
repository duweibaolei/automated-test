package com.dwl.service.quality.application.handler.report.generation;

import com.dwl.common.enums.SourceType;
import com.dwl.model.domain.execution.support.ExecutionAttemptSupport;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.model.domain.quality.port.TaskCompletionSnapshot;
import com.dwl.model.domain.quality.port.TaskExecutionSnapshot;
import com.dwl.model.domain.quality.repository.TestReportRepository;
import com.dwl.service.quality.application.support.PassRateCalculator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import com.dwl.service.quality.application.handler.report.stats.DrilldownSnapshotProjection;
import com.dwl.service.quality.application.handler.report.stats.RefreshDailyQualityStatsCommandHandler;

/**
 * 单次报告生成事务
 * <p>
 * 每次尝试使用独立的新事务，使报告编号重新取号时能读到已提交的最新流水；
 * 报告、执行关联与当日质量统计在同一事务内落库，保证三者一致
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        单次报告生成事务
        
        每次尝试使用独立的新事务，使报告编号重新取号时能读到已提交的最新流水；报告、执行关联与当日质量统计在同一事务内落库，保证三者一致
        """)
public class ReportGenerationTransaction {

    /** 协作依赖：{@link TestReportRepository} */
    private final TestReportRepository testReportRepository;
    /** 协作依赖：{@link ReportSourcePort} */
    private final ReportSourcePort reportSourcePort;
    /** 协作依赖：{@link RefreshDailyQualityStatsCommandHandler} */
    private final RefreshDailyQualityStatsCommandHandler refreshDailyQualityStatsCommandHandler;
    /** 协作依赖：{@link DrilldownSnapshotProjection} */
    private final DrilldownSnapshotProjection drilldownSnapshotProjection;

    /**
     * 在新事务中生成并落库报告
     *
     * @param snapshot   任务完成快照
     * @param reportDate 报告日期
     * @return 报告 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Long persist(TaskCompletionSnapshot snapshot, LocalDate reportDate) {
        int attemptNo = ExecutionAttemptSupport.attemptOf(snapshot.attemptNo());
        List<TaskExecutionSnapshot> executions = reportSourcePort
                .findTaskExecutions(snapshot.taskId(), attemptNo);
        if (executions.isEmpty()) {
            log.warn("跳过报告生成，该执行次数下无执行记录：taskId={}，attempt={}",
                    snapshot.taskId(), attemptNo);
            return null;
        }
        // 每轮执行的最后一条执行记录作为该轮报告的唯一代表
        Long executionId = executions.get(executions.size() - 1).executionId();
        TestReport existing = testReportRepository.findByExecutionId(executionId);
        if (Objects.nonNull(existing)) {
            return existing.getId();
        }

        TestReport report = TestReport.createTaskReport(
                testReportRepository.nextReportNo(reportDate), snapshot.taskId(),
                SourceType.AUTO.getCode(), executionId, attemptNo,
                value(snapshot.totalCount()), value(snapshot.passCount()),
                value(snapshot.failCount()), value(snapshot.skipCount()),
                PassRateCalculator.calculate(snapshot.passCount(), snapshot.failCount()),
                resolveDuration(snapshot));
        for (TaskExecutionSnapshot execution : executions) {
            report.addExecutionRelation(execution.executionId());
        }
        testReportRepository.save(report);

        /* 质量下钻只统计每用例最终尝试的执行记录，避免同一用例的多次重试被重复计入；
         * 报告执行关联保留全量尝试明细作为审计 */
        List<Long> finalExecutionIds = ExecutionAttemptSupport
                .latestPerCase(executions,
                        snapshotExecution -> Objects.isNull(snapshotExecution.caseId())
                                ? snapshotExecution.executionId() : snapshotExecution.caseId(),
                        snapshotExecution -> ExecutionAttemptSupport.retryIndexOf(snapshotExecution.retryIndex()))
                .stream()
                .map(TaskExecutionSnapshot::executionId)
                .toList();
        drilldownSnapshotProjection.capture(report, finalExecutionIds);
        refreshDailyQualityStatsCommandHandler.handle(reportDate);
        log.info("任务报告已生成：reportNo={}，taskId={}，attempt={}，relations={}",
                report.getReportNo(), snapshot.taskId(), attemptNo, executions.size());
        return report.getId();
    }

    /**
     * 空值转 0
     *
     * @param value 计数值
     * @return 非空计数值
     */
    private int value(Integer value) {
        return Objects.isNull(value) ? 0 : value;
    }

    /**
     * 解析任务耗时
     *
     * @param snapshot 任务完成快照
     * @return 耗时毫秒数，无法计算返回 null
     */
    private Long resolveDuration(TaskCompletionSnapshot snapshot) {
        if (Objects.nonNull(snapshot.durationMs())) {
            return snapshot.durationMs();
        }
        if (Objects.isNull(snapshot.startTime()) || Objects.isNull(snapshot.endTime())) {
            return null;
        }
        return Duration.between(snapshot.startTime(), snapshot.endTime()).toMillis();
    }
}
