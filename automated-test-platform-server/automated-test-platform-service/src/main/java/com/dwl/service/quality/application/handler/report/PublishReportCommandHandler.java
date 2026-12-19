package com.dwl.service.quality.application.handler.report;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.repository.TestReportRepository;
import com.dwl.service.quality.application.command.PublishReportCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 发布报告命令处理器
 * <p>
 * 流程：校验报告存在 -> 仅草稿可发布 -> 置为已发布
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        发布报告命令处理器
        
        流程：校验报告存在 -> 仅草稿可发布 -> 置为已发布
        """)
public class PublishReportCommandHandler {

    private final TestReportRepository testReportRepository;

    /**
     * 处理发布报告命令
     *
     * @param command 发布报告命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(PublishReportCommand command) {
        TestReport report = testReportRepository.findById(command.getReportId());
        if (Objects.isNull(report)) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        report.publish();
        testReportRepository.save(report);
        log.info("报告已发布：reportId={}，reportNo={}",
                report.getId(), report.getReportNo());
    }
}
