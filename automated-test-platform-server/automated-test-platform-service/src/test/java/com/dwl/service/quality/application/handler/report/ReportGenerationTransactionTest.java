package com.dwl.service.quality.application.handler.report;

import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.model.domain.quality.port.TaskCompletionSnapshot;
import com.dwl.model.domain.quality.port.TaskExecutionSnapshot;
import com.dwl.model.domain.quality.repository.TestReportRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
import com.dwl.service.quality.application.handler.report.generation.ReportGenerationTransaction;
import com.dwl.service.quality.application.handler.report.stats.DrilldownSnapshotProjection;
import com.dwl.service.quality.application.handler.report.stats.RefreshDailyQualityStatsCommandHandler;

/**
 * 单次报告生成事务测试
 * <p>
 * 覆盖报告重试口径：报告执行关联保留全部尝试明细用于审计，
 * 质量下钻只统计每用例最终尝试，避免同一用例的多次重试被重复计入；
 * 同一代表执行记录已生成报告时直接返回既有 ID
 *
 * @Author ByDWL
 */
class ReportGenerationTransactionTest {

    private final TestReportRepository testReportRepository = mock(TestReportRepository.class);
    private final ReportSourcePort reportSourcePort = mock(ReportSourcePort.class);
    private final RefreshDailyQualityStatsCommandHandler refreshDailyQualityStatsCommandHandler =
            mock(RefreshDailyQualityStatsCommandHandler.class);
    private final DrilldownSnapshotProjection drilldownSnapshotProjection =
            mock(DrilldownSnapshotProjection.class);

    private final ReportGenerationTransaction transaction = new ReportGenerationTransaction(
            testReportRepository, reportSourcePort, refreshDailyQualityStatsCommandHandler,
            drilldownSnapshotProjection);

    /**
     * 初始化仓储桩：模拟仓储保存时回填雪花 ID 并返回聚合根
     */
    public ReportGenerationTransactionTest() {
        when(testReportRepository.save(any(TestReport.class))).thenAnswer(invocation -> {
            TestReport report = invocation.getArgument(0, TestReport.class);
            report.setId(999L);
            return report;
        });
    }

    /**
     * 报告关联保留全量尝试，质量下钻只收每用例最终尝试
     */
    @Test
    @DisplayName("报告关联保留全量尝试且质量下钻只收最终尝试")
    void captureOnlyFinalAttemptPerCase() {
        /* case1 首次失败 retry0、重试通过 retry1；case2 单次通过 */
        List<TaskExecutionSnapshot> executions = List.of(
                new TaskExecutionSnapshot(11L, 100L, "failed", 0),
                new TaskExecutionSnapshot(12L, 100L, "passed", 1),
                new TaskExecutionSnapshot(13L, 200L, "passed", 0));
        when(reportSourcePort.findTaskExecutions(1L, 1)).thenReturn(executions);
        when(testReportRepository.nextReportNo(any())).thenReturn("RPT-20261218-0001");

        Long reportId = transaction.persist(snapshot(), LocalDate.of(2026, 12, 18));

        assertThat(reportId).isNotNull();
        ArgumentCaptor<TestReport> reportCaptor = ArgumentCaptor.forClass(TestReport.class);
        verify(testReportRepository).save(reportCaptor.capture());
        TestReport saved = reportCaptor.getValue();
        assertThat(saved.getExecutionRelations()).hasSize(3);

        ArgumentCaptor<List<Long>> idsCaptor = ArgumentCaptor.forClass(List.class);
        verify(drilldownSnapshotProjection).capture(any(TestReport.class), idsCaptor.capture());
        assertThat(idsCaptor.getValue()).containsExactly(12L, 13L);
        verify(refreshDailyQualityStatsCommandHandler).handle(LocalDate.of(2026, 12, 18));
    }

    /**
     * 同一代表执行记录已生成报告时直接返回既有 ID
     */
    @Test
    @DisplayName("报告已存在时直接返回既有 ID")
    void returnExistingWhenReportAlreadyGenerated() {
        List<TaskExecutionSnapshot> executions = List.of(
                new TaskExecutionSnapshot(11L, 100L, "failed", 0));
        when(reportSourcePort.findTaskExecutions(1L, 1)).thenReturn(executions);
        TestReport existing = TestReport.createTaskReport("RPT-20261218-0001", 1L,
                "manual", 11L, 1, 1, 0, 0, 0, BigDecimal.ZERO, 1000L);
        when(testReportRepository.findByExecutionId(11L)).thenReturn(existing);

        Long reportId = transaction.persist(snapshot(), LocalDate.of(2026, 12, 18));

        assertThat(reportId).isEqualTo(existing.getId());
        verify(testReportRepository, never()).save(any());
        verify(drilldownSnapshotProjection, never()).capture(any(), anyList());
    }

    /**
     * 空重试序号的同一用例记录仍按最终一条筛选
     */
    @Test
    @DisplayName("空重试序号仍按最终一条筛选")
    void keepLatestWhenRetryIndexMissing() {
        List<TaskExecutionSnapshot> executions = List.of(
                new TaskExecutionSnapshot(11L, 100L, "failed", null),
                new TaskExecutionSnapshot(12L, 100L, "failed", null));
        when(reportSourcePort.findTaskExecutions(1L, 1)).thenReturn(executions);
        when(testReportRepository.nextReportNo(any())).thenReturn("RPT-20261218-0002");

        transaction.persist(snapshot(), LocalDate.of(2026, 12, 18));

        ArgumentCaptor<List<Long>> idsCaptor = ArgumentCaptor.forClass(List.class);
        verify(drilldownSnapshotProjection).capture(any(TestReport.class), idsCaptor.capture());
        assertThat(idsCaptor.getValue()).containsExactly(12L);
    }

    /**
     * 该执行次数下无执行记录时跳过报告生成
     */
    @Test
    @DisplayName("无执行记录时跳过报告生成")
    void skipWhenNoExecutions() {
        when(reportSourcePort.findTaskExecutions(1L, 1)).thenReturn(List.of());

        Long reportId = transaction.persist(snapshot(), LocalDate.of(2026, 12, 18));

        assertThat(reportId).isNull();
        verify(testReportRepository, never()).save(any());
    }

    /**
     * 构造任务完成快照
     *
     * @return 任务完成快照
     */
    private TaskCompletionSnapshot snapshot() {
        return new TaskCompletionSnapshot(1L, "TK-0001", "冒烟任务", "completed",
                2, 2, 0, 0, LocalDateTime.of(2026, 12, 18, 10, 0),
                LocalDateTime.of(2026, 12, 18, 10, 1), 60000L, 1);
    }
}
