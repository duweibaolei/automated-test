package com.dwl.web.quality.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.service.quality.application.command.AnalyzeRootCauseCommand;
import com.dwl.service.quality.application.command.MarkFailureCommand;
import com.dwl.service.quality.application.command.PublishReportCommand;
import com.dwl.service.quality.application.command.UpdateReportConclusionCommand;
import com.dwl.service.quality.application.export.ExportPayload;
import com.dwl.service.quality.application.export.ReportExportService;
import com.dwl.service.quality.application.query.QualityTrendQuery;
import com.dwl.service.quality.application.query.ReportPageQuery;
import com.dwl.service.quality.application.query.RootCauseQuery;
import com.dwl.service.quality.application.service.report.ReportAnalysisQueryService;
import com.dwl.service.quality.application.service.report.ReportCommandService;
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
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;
import static com.dwl.common.constant.quality.QualityConstant.*;

/**
 * 测试报告控制器
 * <p>
 * 报告中心与质量趋势的读写接口；Controller 按查询、分析、命令、根因和导出分组依赖应用服务，
 * 查询与导出要求 test:report:read，发布与手动结论要求 test:report:write
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "测试报告", description = """
        测试报告控制器
        
        报告中心与质量趋势的读写接口；Controller 按查询、分析、命令、根因和导出分组依赖应用服务，
        查询与导出要求 test:report:read，发布与手动结论要求 test:report:write
        """)
public class TestReportController implements ApiActionProvider {

    private final ReportQueryService reportQueryService;
    private final ReportAnalysisQueryService reportAnalysisQueryService;
    private final ReportCommandService reportCommandService;
    private final RootCauseService rootCauseService;
    private final ReportExportService reportExportService;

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
     * 触发 AI 根因分析
     *
     * @param id          报告 ID
     * @param executionId 执行记录 ID
     * @return 分析结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_WRITE)
    @Operation(summary = "触发 AI 根因分析", description = """
            对该失败执行记录调用 AI 根因分析并落库，重复分析覆盖原结果；
            报告不存在返回 4001，执行记录不属于报告返回 4006，无错误信息返回 400，
            AI 不可用/超时/返回异常分别返回 5002/5003/5004
            5002/5003/5004
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "分析成功"),
            @ApiResponse(responseCode = "500", description = "报告或执行记录不合法、无错误信息或 AI 服务异常")
    })
    public R<RootCauseVO> analyzeRootCause(
            @RequestParam Long id,
            @RequestParam Long executionId) {
        return R.ok(rootCauseService.analyzeRootCause(AnalyzeRootCauseCommand.builder()
                .reportId(id).executionId(executionId).build()));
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

    /**
     * 更新报告手动结论
     *
     * @param id      报告 ID
     * @param command 更新报告手动结论命令
     * @return 空响应
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_WRITE)
    @Operation(summary = "更新报告手动结论", description = "更新报告的人工结论与备注，不改变统计字段与发布状态；报告不存在返回 4001")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "更新成功"),
            @ApiResponse(responseCode = "500", description = "测试报告不存在")
    })
    public R<Void> updateConclusion(
            @RequestParam Long id,
            @Valid @RequestBody UpdateReportConclusionCommand command) {
        command.setReportId(id);
        reportCommandService.updateConclusion(command);
        return R.ok();
    }

    /**
     * 手动标记失败原因
     *
     * @param id          报告 ID
     * @param executionId 执行记录 ID
     * @param command     手动标记失败原因命令
     * @return 空响应
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_WRITE)
    @Operation(summary = "手动标记失败原因", description = """
            为报告中的失败执行记录标记真实原因（bug/flaky/env），重复标记覆盖原标记；
            报告不存在返回 4001，失败原因不合法返回 4005，执行记录不属于报告返回 4006
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "标记成功"),
            @ApiResponse(responseCode = "500", description = "报告不存在、失败原因不合法或执行记录不属于报告")
    })
    public R<Void> markFailure(
            @RequestParam Long id,
            @RequestParam Long executionId,
            @Valid @RequestBody MarkFailureCommand command) {
        command.setReportId(id);
        command.setExecutionId(executionId);
        reportCommandService.markFailure(command);
        return R.ok();
    }

    /**
     * 发布报告
     *
     * @param id 报告 ID
     * @return 空响应
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_REPORT_WRITE)
    @AuditLog(module = "quality", action = "report_publish", targetType = "report")
    @Operation(summary = "发布测试报告", description = "仅草稿报告可发布，发布后状态变为 published；报告不存在返回 4001，状态不允许返回 4002")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "发布成功"),
            @ApiResponse(responseCode = "500", description = "测试报告不存在或状态不允许")
    })
    public R<Void> publish(
            @AuditTargetId @RequestParam Long id) {
        reportCommandService.publish(PublishReportCommand.builder().reportId(id).build());
        return R.ok();
    }

    /**
     * 导出报告或质量趋势
     *
     * @param target 导出对象：report、trend
     * @param id     报告 ID，导出报告时必填
     * @param days   最近天数，导出趋势时使用
     * @param format 导出格式：csv/excel
     * @return 文件下载响应
     */
    @ApiAction("export")
    @PreAuthorize(PermissionConstant.HAS_REPORT_READ)
    @AuditLog(module = "quality", action = "export", targetType = "report")
    @Operation(summary = "导出报告或质量趋势", description = "统一导出测试报告与质量趋势，支持 csv 与 excel；报告 ID 或天数按导出对象传入")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "导出成功"),
            @ApiResponse(responseCode = "500", description = "导出参数、报告或格式不支持")
    })
    public ResponseEntity<byte[]> export(
            @AuditActionParam
            @RequestParam String target,
            @AuditTargetId @RequestParam(required = false) Long id,
            @RequestParam(required = false) Integer days,
            @RequestParam(defaultValue = FORMAT_CSV) String format) {
        return switch (target) {
            case EXPORT_TARGET_REPORT -> {
                if (Objects.isNull(id)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "导出报告时报告 ID 不能为空");
                }
                yield download(reportExportService.exportReport(id, format));
            }
            case EXPORT_TARGET_TREND -> download(reportExportService.exportTrend(
                    Objects.isNull(days) ? 30 : days, format));
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的导出对象：" + target);
        };
    }

    /**
     * 构造文件下载响应
     *
     * @param payload 导出文件载荷
     * @return 文件下载响应
     */
    private ResponseEntity<byte[]> download(ExportPayload payload) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(payload.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .contentLength(payload.content().length)
                .body(payload.content());
    }
}
