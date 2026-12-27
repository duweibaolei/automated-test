package com.dwl.service.quality.application.handler.report.query.report;

import com.dwl.dao.quality.mapper.AiRootCauseMapper;
import com.dwl.dao.quality.mapper.ManualFailureMarkMapper;
import com.dwl.dao.quality.mapper.ReportExecutionRelationMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import com.dwl.model.domain.quality.port.FailedCaseSnapshot;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.model.domain.quality.port.TaskExecutionSnapshot;
import com.dwl.service.quality.application.vo.FailedCaseVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 报告失败用例查询处理器测试
 * <p>
 * 覆盖重试通过后不再展示历史失败、同一用例多次失败只展示最终失败记录的查询口径。
 *
 * @Author ByDWL
 */
class ReportFailedCaseQueryHandlerTest {

    private final TestReportMapper testReportMapper = mock(TestReportMapper.class);
    private final ReportExecutionRelationMapper reportExecutionRelationMapper =
            mock(ReportExecutionRelationMapper.class);
    private final ReportSourcePort reportSourcePort = mock(ReportSourcePort.class);
    private final ManualFailureMarkMapper manualFailureMarkMapper = mock(ManualFailureMarkMapper.class);
    private final AiRootCauseMapper aiRootCauseMapper = mock(AiRootCauseMapper.class);

    private final ReportFailedCaseQueryHandler handler = new ReportFailedCaseQueryHandler(
            testReportMapper, reportExecutionRelationMapper, reportSourcePort,
            manualFailureMarkMapper, aiRootCauseMapper);

    /**
     * 先失败后重试通过的用例不进入失败列表，多次失败的用例只返回最终失败记录
     */
    @Test
    @DisplayName("失败列表只保留每用例最终尝试且排除已重试通过的历史失败")
    void shouldReturnOnlyFinalFailedAttemptPerCase() {
        TestReport report = new TestReport();
        report.setId(100L);
        report.setTaskId(1L);
        report.setAttemptNo(1);
        when(testReportMapper.selectById(100L)).thenReturn(report);
        when(reportExecutionRelationMapper.selectList(any())).thenReturn(List.of(
                ReportExecutionRelation.create(100L, 11L),
                ReportExecutionRelation.create(100L, 12L),
                ReportExecutionRelation.create(100L, 13L),
                ReportExecutionRelation.create(100L, 14L)));
        when(reportSourcePort.findTaskExecutions(1L, 1)).thenReturn(List.of(
                new TaskExecutionSnapshot(11L, 1001L, "failed", 0),
                new TaskExecutionSnapshot(12L, 1001L, "passed", 1),
                new TaskExecutionSnapshot(13L, 1002L, "failed", 0),
                new TaskExecutionSnapshot(14L, 1002L, "failed", 1)));
        when(reportSourcePort.findFailedCases(List.of(14L))).thenReturn(List.of(
                failedSnapshot(14L, 1002L, 1, "最终失败")));
        when(manualFailureMarkMapper.selectList(any())).thenReturn(List.of());
        when(aiRootCauseMapper.selectList(any())).thenReturn(List.of());

        List<FailedCaseVO> result = handler.handle(100L);

        assertThat(result).extracting(FailedCaseVO::getExecutionId)
                .containsExactly(14L);
        assertThat(result).extracting(FailedCaseVO::getErrorMessage)
                .containsExactly("最终失败");
        verify(reportSourcePort).findFailedCases(List.of(14L));
    }

    /**
     * 构造失败用例快照
     *
     * @param executionId 执行记录 ID
     * @param caseId      用例 ID
     * @param retryIndex  重试序号
     * @param errorMessage 错误信息
     * @return 失败用例快照
     */
    private FailedCaseSnapshot failedSnapshot(Long executionId, Long caseId, int retryIndex, String errorMessage) {
        LocalDateTime start = LocalDateTime.of(2026, 12, 28, 9, 0);
        return new FailedCaseSnapshot(executionId, caseId, "TC-0002", "登录失败用例", "failed",
                retryIndex, 4, errorMessage, null, 150L, start, start.plusSeconds(1));
    }
}