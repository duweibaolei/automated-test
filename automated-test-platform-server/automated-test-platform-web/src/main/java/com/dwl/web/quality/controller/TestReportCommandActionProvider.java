package com.dwl.web.quality.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.service.quality.application.command.AnalyzeRootCauseCommand;
import com.dwl.service.quality.application.command.MarkFailureCommand;
import com.dwl.service.quality.application.command.PublishReportCommand;
import com.dwl.service.quality.application.command.UpdateReportConclusionCommand;
import com.dwl.service.quality.application.export.ExportPayload;
import com.dwl.service.quality.application.export.ReportExportService;
import com.dwl.service.quality.application.service.report.ReportCommandService;
import com.dwl.service.quality.application.service.report.RootCauseService;
import com.dwl.service.quality.application.vo.RootCauseVO;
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
import java.util.Objects;

import static com.dwl.common.constant.quality.QualityConstant.*;

/**
 * 测试报告写操作动作提供器
 * <p>
 * 质量报表域报告发布、手动结论、失败标记、AI 根因触发与导出的写操作动作，动作编码沿用 testReport.*；
 * 只依赖报告命令、根因与导出应用服务，读操作见 {@link TestReportQueryActionProvider}
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "testReport")
@RequiredArgsConstructor
@Tag(name = "测试报告", description = """
        测试报告写操作动作提供器
        
        质量报表域报告发布、手动结论、失败标记、AI 根因触发与导出的写操作动作，动作编码沿用 testReport.*；
        只依赖报告命令、根因与导出应用服务，读操作见 TestReportQueryActionProvider
        """)
public class TestReportCommandActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link ReportCommandService} */
    private final ReportCommandService reportCommandService;
    /** 协作依赖：{@link RootCauseService} */
    private final RootCauseService rootCauseService;
    /** 协作依赖：{@link ReportExportService} */
    private final ReportExportService reportExportService;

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
