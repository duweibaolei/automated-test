package com.dwl.service.quality.application.service.report;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.quality.application.handler.report.query.quality.ChangeQualityQueryHandler;
import com.dwl.service.quality.application.handler.report.query.quality.LinkAnalysisQueryHandler;
import com.dwl.service.quality.application.vo.ChangeQualityResultVO;
import com.dwl.service.quality.application.vo.LinkAnalysisResultVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 报告分析查询应用服务
 * <p>
 * 只编排链路分析与变更质量查询，读操作走 QueryHandler。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        报告分析查询应用服务
        
        只编排链路分析与变更质量查询，读操作走 QueryHandler。
        """)
public class ReportAnalysisQueryService implements ApplicationService {

    /** 协作依赖：{@link LinkAnalysisQueryHandler} */
    private final LinkAnalysisQueryHandler linkAnalysisQueryHandler;
    /** 协作依赖：{@link ChangeQualityQueryHandler} */
    private final ChangeQualityQueryHandler changeQualityQueryHandler;

    /**
     * 查询链路分析
     *
     * @param reportId 报告 ID
     * @return 链路分析结果
     */
    public LinkAnalysisResultVO linkAnalysis(Long reportId) {
        log.info("查询链路分析：reportId={}", reportId);
        return linkAnalysisQueryHandler.handle(reportId);
    }

    /**
     * 查询变更质量
     *
     * @param reportId 报告 ID
     * @return 变更质量结果
     */
    public ChangeQualityResultVO changeQuality(Long reportId) {
        log.info("查询变更质量：reportId={}", reportId);
        return changeQualityQueryHandler.handle(reportId);
    }
}
