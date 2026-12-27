package com.dwl.service.quality.application.service.report;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.quality.application.command.AnalyzeRootCauseCommand;
import com.dwl.service.quality.application.handler.rootcause.AnalyzeRootCauseCommandHandler;
import com.dwl.service.quality.application.handler.rootcause.RootCauseQueryHandler;
import com.dwl.service.quality.application.query.RootCauseQuery;
import com.dwl.service.quality.application.vo.RootCauseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 根因分析应用服务
 * <p>
 * 编排 AI 根因分析触发与结果查询。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        根因分析应用服务
        
        编排 AI 根因分析触发与结果查询。
        """)
public class RootCauseService implements ApplicationService {

    /** 协作依赖：{@link AnalyzeRootCauseCommandHandler} */
    private final AnalyzeRootCauseCommandHandler analyzeRootCauseCommandHandler;
    /** 协作依赖：{@link RootCauseQueryHandler} */
    private final RootCauseQueryHandler rootCauseQueryHandler;

    /**
     * 触发 AI 根因分析
     *
     * @param command AI 根因分析命令
     * @return 分析结果
     */
    public RootCauseVO analyzeRootCause(AnalyzeRootCauseCommand command) {
        log.info("分析根因：reportId={}，executionId={}",
                command.getReportId(), command.getExecutionId());
        return analyzeRootCauseCommandHandler.handle(command);
    }

    /**
     * 查询 AI 根因分析结果
     *
     * @param query 根因查询
     * @return 分析结果，尚未分析返回 null
     */
    public RootCauseVO getRootCause(RootCauseQuery query) {
        log.info("查询根因分析结果：reportId={}，executionId={}",
                query.getReportId(), query.getExecutionId());
        return rootCauseQueryHandler.handle(query);
    }
}
