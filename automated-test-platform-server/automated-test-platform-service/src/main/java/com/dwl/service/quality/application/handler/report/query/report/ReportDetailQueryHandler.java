package com.dwl.service.quality.application.handler.report.query.report;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.service.quality.application.assembler.ReportVoAssembler;
import com.dwl.service.quality.application.vo.TestReportVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 测试报告详情查询处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportDetailQueryHandler {

    /** 协作依赖：{@link TestReportMapper} */
    private final TestReportMapper testReportMapper;
    /** 协作依赖：{@link ReportSourcePort} */
    private final ReportSourcePort reportSourcePort;

    /**
     * 处理报告详情查询
     *
     * @param reportId 报告 ID
     * @return 报告详情
     */
    public TestReportVO handle(Long reportId) {
        TestReport report = testReportMapper.selectById(reportId);
        if (Objects.isNull(report)) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        Map<Long, String> taskNames = Objects.isNull(report.getTaskId())
                ? Map.of()
                : reportSourcePort.findTaskNames(List.of(report.getTaskId()));
        return ReportVoAssembler.toVO(report, taskNames.get(report.getTaskId()));
    }
}
