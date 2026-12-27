package com.dwl.service.quality.application.service.report;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.quality.application.handler.report.query.quality.QualityTrendQueryHandler;
import com.dwl.service.quality.application.handler.report.query.report.ReportDetailQueryHandler;
import com.dwl.service.quality.application.handler.report.query.report.ReportFailedCaseQueryHandler;
import com.dwl.service.quality.application.handler.report.query.report.ReportPageQueryHandler;
import com.dwl.service.quality.application.query.QualityTrendQuery;
import com.dwl.service.quality.application.query.ReportPageQuery;
import com.dwl.service.quality.application.vo.FailedCaseVO;
import com.dwl.service.quality.application.vo.QualityTrendVO;
import com.dwl.service.quality.application.vo.TestReportVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 测试报告查询应用服务
 * <p>
 * 编排报告分页、详情、失败用例与质量趋势查询，读操作走 QueryHandler。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试报告查询应用服务
        
        编排报告分页、详情、失败用例与质量趋势查询，读操作走 QueryHandler。
        """)
public class ReportQueryService implements ApplicationService {

    /** 协作依赖：{@link ReportPageQueryHandler} */
    private final ReportPageQueryHandler reportPageQueryHandler;
    /** 协作依赖：{@link ReportDetailQueryHandler} */
    private final ReportDetailQueryHandler reportDetailQueryHandler;
    /** 协作依赖：{@link ReportFailedCaseQueryHandler} */
    private final ReportFailedCaseQueryHandler reportFailedCaseQueryHandler;
    /** 协作依赖：{@link QualityTrendQueryHandler} */
    private final QualityTrendQueryHandler qualityTrendQueryHandler;

    /**
     * 分页查询测试报告
     *
     * @param query 报告分页查询
     * @return 分页结果
     */
    public PageResult<TestReportVO> page(ReportPageQuery query) {
        log.info("分页查询测试报告：keyword={}，reportType={}，status={}",
                query.getKeyword(), query.getReportType(), query.getStatus());
        return reportPageQueryHandler.handle(query);
    }

    /**
     * 查询报告详情
     *
     * @param reportId 报告 ID
     * @return 报告详情
     */
    public TestReportVO detail(Long reportId) {
        log.info("查询测试报告详情：reportId={}", reportId);
        return reportDetailQueryHandler.handle(reportId);
    }

    /**
     * 查询报告失败用例
     *
     * @param reportId 报告 ID
     * @return 失败用例列表
     */
    public List<FailedCaseVO> failedCases(Long reportId) {
        log.info("查询报告失败用例：reportId={}", reportId);
        return reportFailedCaseQueryHandler.handle(reportId);
    }

    /**
     * 查询质量趋势
     *
     * @param query 质量趋势查询
     * @return 日统计列表
     */
    public List<QualityTrendVO> qualityTrend(QualityTrendQuery query) {
        log.info("查询质量趋势：days={}，envId={}，browserType={}",
                query.getDays(), query.getEnvId(), query.getBrowserType());
        return qualityTrendQueryHandler.handle(query);
    }
}
