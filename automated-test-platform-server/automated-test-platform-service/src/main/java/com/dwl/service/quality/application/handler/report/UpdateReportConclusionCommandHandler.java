package com.dwl.service.quality.application.handler.report;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.repository.TestReportRepository;
import com.dwl.service.quality.application.command.UpdateReportConclusionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新报告手动结论命令处理器
 * <p>
 * 流程：校验报告存在 -> 写入人工结论与备注
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新报告手动结论命令处理器
        
        流程：校验报告存在 -> 写入人工结论与备注
        """)
public class UpdateReportConclusionCommandHandler {

    private final TestReportRepository testReportRepository;

    /**
     * 处理更新报告手动结论命令
     *
     * @param command 更新报告手动结论命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateReportConclusionCommand command) {
        TestReport report = testReportRepository.findById(command.getReportId());
        if (Objects.isNull(report)) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }

        report.updateManualConclusion(command.getConclusion(), command.getRemark());
        testReportRepository.save(report);
        log.info("报告结论已更新：reportId={}", command.getReportId());
    }
}
