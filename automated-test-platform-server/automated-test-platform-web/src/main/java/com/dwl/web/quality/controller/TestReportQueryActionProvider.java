package com.dwl.web.quality.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.service.quality.application.query.QualityTrendQuery;
import com.dwl.service.quality.application.query.ReportPageQuery;
import com.dwl.service.quality.application.query.RootCauseQuery;
import com.dwl.service.quality.application.service.report.ReportAnalysisQueryService;
import com.dwl.service.quality.application.service.report.ReportQueryService;
import com.dwl.service.quality.application.service.report.RootCauseService;
import com.dwl.service.quality.application.vo.*;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;

/**
 * 测试报告查询动作提供器
 * <p>
 * 质量报表域报告中心与质量趋势的只读动作，动作编码沿用 testReport.*；
 * 只依赖报告查询、分析查询与根因查询应用服务，写操作见 {@link TestReportCommandActionProvider}
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "testReport")
@RequiredArgsConstructor
@Tag(name = "测试报告", description = """
        测试报告查询动作提供器
        
        质量报表域报告中心与质量趋势的只读动作，动作编码沿用 testReport.*；
        只依赖报告查询、分析查询与根因查询应用服务，写操作见 TestReportCommandActionProvider
        """)
public class TestReportQueryActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link ReportQueryService} */
    private final ReportQueryService reportQueryService;
    /** 协作依赖：{@link ReportAnalysisQueryService} */
    private final ReportAnalysisQueryService reportAnalysisQueryService;
    /** 协作依赖：{@link RootCauseService} */
    private final RootCauseService rootCauseService;

    /**
     * 分页查询测试报告
     *
     * @param pageNum    页码
     * @param pageSize   每页条数
     * @param taskId     任务 ID
     * @param keyword    报告编号关键字
     * @param reportType 报告类型
     * @param status     报告状态
     * @return 分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @Operation(summary = "分页查询测试报告", description = "分页查询测试报告，支持任务 ID、报告编号关键字、类型与状态筛选")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "分页参数不合法")
    })
    public R<PageResult<TestReportVO>> pageReports(
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize,
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String reportType,
            @RequestParam(required = false) String status) {
        return R.ok(reportQueryService.page(ReportPageQuery.builder()
                .pageNum(pageNum).pageSize(pageSize).taskId(taskId).keyword(keyword)
                .reportType(reportType).status(status).build()));
    }

    /**
     * 查询质量趋势
     *
     * @param days        最近天数
     * @param envId       执行环境 ID 过滤
     * @param browserType 浏览器类型过滤
     * @return 日统计列表
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @Operation(summary = "查询质量趋势", description = """
            按任务结束时间归日返回最近 N 天的质量日统计，按环境与浏览器维度拆分，支持维度过滤；
            同日同维度快照覆盖重算；N 范围 1-90
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "查询天数不合法")
    })
    public R<List<QualityTrendVO>> qualityTrend(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(required = false) Long envId,
            @RequestParam(required = false) String browserType) {
        return R.ok(reportQueryService.qualityTrend(QualityTrendQuery.builder()
                .days(days).envId(envId).browserType(browserType).build()));
    }

    /**
     * 查询报告详情
     *
     * @param id 报告 ID
     * @return 报告详情
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @Operation(summary = "查询测试报告详情", description = "查询单份测试报告的统计、AI 摘要与手动结论；报告不存在返回 4001")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "测试报告不存在")
    })
    public R<TestReportVO> reportDetail(
            @RequestParam Long id) {
        return R.ok(reportQueryService.detail(id));
    }

    /**
     * 查询报告失败用例
     *
     * @param id 报告 ID
     * @return 失败用例列表
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @Operation(summary = "查询报告失败用例", description = "返回报告中 failed/error 的执行记录及用例编号、错误信息与截图；报告不存在返回 4001")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "测试报告不存在")
    })
    public R<List<FailedCaseVO>> failedCases(
            @RequestParam Long id) {
        return R.ok(reportQueryService.failedCases(id));
    }

    /**
     * 查询 AI 根因分析结果
     *
     * @param id          报告 ID
     * @param executionId 执行记录 ID
     * @return 分析结果，尚未分析返回空数据
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @Operation(summary = "查询 AI 根因分析结果", description = "返回该失败执行记录最新的 AI 根因分析；报告不存在返回 4001，执行记录不属于报告返回 4006")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "报告不存在或执行记录不属于报告")
    })
    public R<RootCauseVO> getRootCause(
            @RequestParam Long id,
            @RequestParam Long executionId) {
        return R.ok(rootCauseService.getRootCause(RootCauseQuery.builder()
                .reportId(id).executionId(executionId).build()));
    }

    /**
     * 查询链路分析
     *
     * @param id 报告 ID
     * @return 链路分析结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @Operation(summary = "查询链路分析", description = "返回报告落库的链路级与节点级质量统计；报告不存在返回 4001")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "报告不存在")
    })
    public R<LinkAnalysisResultVO> linkAnalysis(
            @RequestParam Long id) {
        return R.ok(reportAnalysisQueryService.linkAnalysis(id));
    }

    /**
     * 查询变更质量
     *
     * @param id 报告 ID
     * @return 变更质量结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @Operation(summary = "查询变更质量", description = "返回报告关联变更分析的用例粒度质量（用例通过率与缺陷数）；报告不存在返回 4001")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "报告不存在")
    })
    public R<ChangeQualityResultVO> changeQuality(
            @RequestParam Long id) {
        return R.ok(reportAnalysisQueryService.changeQuality(id));
    }
}
