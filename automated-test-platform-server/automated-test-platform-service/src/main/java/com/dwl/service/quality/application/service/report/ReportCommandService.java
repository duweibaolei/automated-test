package com.dwl.service.quality.application.service.report;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.quality.application.command.MarkFailureCommand;
import com.dwl.service.quality.application.command.PublishReportCommand;
import com.dwl.service.quality.application.command.UpdateReportConclusionCommand;
import com.dwl.service.quality.application.handler.report.command.MarkFailureCommandHandler;
import com.dwl.service.quality.application.handler.report.command.PublishReportCommandHandler;
import com.dwl.service.quality.application.handler.report.command.UpdateReportConclusionCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试报告写应用服务
 * <p>
 * 编排报告发布、手动结论与失败原因标记，写操作走 CommandHandler。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试报告写应用服务
        
        编排报告发布、手动结论与失败原因标记，写操作走 CommandHandler。
        """)
public class ReportCommandService implements ApplicationService {

    /** 协作依赖：{@link PublishReportCommandHandler} */
    private final PublishReportCommandHandler publishReportCommandHandler;
    /** 协作依赖：{@link UpdateReportConclusionCommandHandler} */
    private final UpdateReportConclusionCommandHandler updateReportConclusionCommandHandler;
    /** 协作依赖：{@link MarkFailureCommandHandler} */
    private final MarkFailureCommandHandler markFailureCommandHandler;

    /**
     * 发布报告
     *
     * @param command 发布报告命令
     */
    public void publish(PublishReportCommand command) {
        log.info("发布测试报告：reportId={}", command.getReportId());
        publishReportCommandHandler.handle(command);
    }

    /**
     * 更新报告手动结论
     *
     * @param command 更新报告手动结论命令
     */
    public void updateConclusion(UpdateReportConclusionCommand command) {
        log.info("更新测试报告结论：reportId={}", command.getReportId());
        updateReportConclusionCommandHandler.handle(command);
    }

    /**
     * 手动标记失败原因
     *
     * @param command 手动标记失败原因命令
     */
    public void markFailure(MarkFailureCommand command) {
        log.info("标记失败原因：reportId={}，executionId={}，reason={}",
                command.getReportId(), command.getExecutionId(), command.getFailureReason());
        markFailureCommandHandler.handle(command);
    }
}
