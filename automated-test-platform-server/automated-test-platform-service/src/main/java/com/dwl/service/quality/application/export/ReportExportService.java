package com.dwl.service.quality.application.export;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.aggregate.QualityDailyStats;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.service.quality.application.export.TabularExportWriter.Sheet;
import com.dwl.service.quality.application.handler.report.QualityTrendQueryHandler;
import com.dwl.service.quality.application.handler.report.ReportDetailQueryHandler;
import com.dwl.service.quality.application.handler.report.ReportFailedCaseQueryHandler;
import com.dwl.service.quality.application.query.QualityTrendQuery;
import com.dwl.service.quality.application.vo.FailedCaseVO;
import com.dwl.service.quality.application.vo.QualityTrendVO;
import com.dwl.service.quality.application.vo.TestReportVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 报告导出服务
 * <p>
 * 导出测试报告（概览 + 失败用例）与质量趋势，仅支持 CSV 与 Excel，
 * 数据来源全部复用既有查询处理器，不重复读取其他域
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        报告导出服务
        
        导出测试报告（概览 + 失败用例）与质量趋势，仅支持 CSV 与 Excel，数据来源全部复用既有查询处理器，不重复读取其他域
        """)
public class ReportExportService {

    /**
     * 文件名日期格式
     */
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /**
     * 报告概览表头
     */
    private static final List<String> SUMMARY_HEADERS = List.of("指标", "值");

    /**
     * 失败用例表头
     */
    private static final List<String> FAILED_CASE_HEADERS = List.of(
            "用例编号", "用例名称", "执行状态", "失败步骤", "错误信息", "截图");

    /**
     * 质量趋势表头
     */
    private static final List<String> TREND_HEADERS = List.of(
            "日期", "环境ID", "环境名称", "浏览器", "总用例数", "执行记录数", "通过数", "失败数",
            "通过率(%)", "新增缺陷", "解决缺陷", "自动用例", "手动用例", "混合用例");

    private final ReportDetailQueryHandler reportDetailQueryHandler;
    private final ReportFailedCaseQueryHandler reportFailedCaseQueryHandler;
    private final QualityTrendQueryHandler qualityTrendQueryHandler;
    private final TabularExportWriter tabularExportWriter;

    /**
     * 导出单份测试报告
     *
     * @param reportId   报告 ID
     * @param formatCode 导出格式：csv/excel
     * @return 导出文件载荷
     */
    public ExportPayload exportReport(Long reportId, String formatCode) {
        ExportFormat format = resolveFormat(formatCode);
        TestReportVO report = reportDetailQueryHandler.handle(reportId);
        List<FailedCaseVO> failedCases = reportFailedCaseQueryHandler.handle(reportId);

        List<List<String>> summaryRows = buildSummaryRows(report);
        List<List<String>> failedRows = buildFailedCaseRows(failedCases);
        byte[] content;
        if (format == ExportFormat.CSV) {
            List<List<String>> rows = new ArrayList<>(summaryRows);
            rows.add(List.of());
            rows.add(FAILED_CASE_HEADERS);
            rows.addAll(failedRows);
            content = tabularExportWriter.csv(rows);
        } else {
            content = tabularExportWriter.excel(List.of(
                    new Sheet("报告概览", SUMMARY_HEADERS, summaryRows),
                    new Sheet("失败用例", FAILED_CASE_HEADERS, failedRows)));
        }
        String fileName = safeFileName(report.get(TestReport::getReportNo)) + "-report." + format.getExtension();
        log.info("报告已导出：reportId={}，format={}，failedCases={}",
                reportId, format.getCode(), failedCases.size());
        return new ExportPayload(fileName, format.getContentType(), content);
    }

    /**
     * 导出质量趋势
     *
     * @param days       最近天数
     * @param formatCode 导出格式：csv/excel
     * @return 导出文件载荷
     */
    public ExportPayload exportTrend(int days, String formatCode) {
        ExportFormat format = resolveFormat(formatCode);
        List<QualityTrendVO> points = qualityTrendQueryHandler.handle(
                QualityTrendQuery.builder().days(days).build());
        List<List<String>> rows = points.stream().map(this::buildTrendRow).toList();
        byte[] content = format == ExportFormat.CSV
                ? tabularExportWriter.csv(joinWithHeader(TREND_HEADERS, rows))
                : tabularExportWriter.excel(List.of(new Sheet("质量趋势", TREND_HEADERS, rows)));
        String fileName = "quality-trend-" + LocalDate.now().format(FILE_DATE)
                + "." + format.getExtension();
        log.info("质量趋势已导出：days={}，format={}，rows={}",
                days, format.getCode(), rows.size());
        return new ExportPayload(fileName, format.getContentType(), content);
    }

    /**
     * 解析导出格式
     *
     * @param formatCode 格式编码
     * @return 导出格式
     */
    private ExportFormat resolveFormat(String formatCode) {
        String code = Objects.isNull(formatCode) || formatCode.isBlank() ? ExportFormat.CSV.getCode() : formatCode;
        ExportFormat format = ExportFormat.of(code);
        if (Objects.isNull(format)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的导出格式：" + formatCode);
        }
        return format;
    }

    /**
     * 构造报告概览行
     *
     * @param report 报告视图
     * @return 概览行
     */
    private List<List<String>> buildSummaryRows(TestReportVO report) {
        return List.of(
                List.of("报告编号", text(report.get(TestReport::getReportNo))),
                List.of("关联任务", text(report.getTaskName())),
                List.of("报告类型", text(report.get(TestReport::getReportType))),
                List.of("报告状态", text(report.get(TestReport::getStatus))),
                List.of("总用例数", text(report.get(TestReport::getTotalCount))),
                List.of("通过数", text(report.getPassedCount())),
                List.of("失败数", text(report.getFailedCount())),
                List.of("跳过数", text(report.getSkippedCount())),
                List.of("通过率(%)", text(report.get(TestReport::getPassRate))),
                List.of("执行耗时(ms)", text(report.get(TestReport::getDurationMs))),
                List.of("手动结论", text(report.get(TestReport::getManualConclusion))),
                List.of("备注", text(report.get(TestReport::getManualRemark))));
    }

    /**
     * 构造失败用例行
     *
     * @param failedCases 失败用例
     * @return 失败用例行
     */
    private List<List<String>> buildFailedCaseRows(List<FailedCaseVO> failedCases) {
        return failedCases.stream().map(item -> List.of(
                        text(item.getCaseNo()), text(item.getCaseName()), text(item.getStatus()),
                        text(item.getFailedStep()), text(item.getErrorMessage()), text(item.getScreenshotUrl())))
                .toList();
    }

    /**
     * 构造质量趋势行
     *
     * @param point 趋势视图
     * @return 趋势行
     */
    private List<String> buildTrendRow(QualityTrendVO point) {
        return List.of(
                text(point.get(QualityDailyStats::getStatDate)),
                text(point.get(QualityDailyStats::getEnvId)),
                text(point.get(QualityDailyStats::getEnvName)),
                text(point.get(QualityDailyStats::getBrowserType)),
                text(point.get(QualityDailyStats::getTotalCases)),
                text(point.get(QualityDailyStats::getTotalExecuted)),
                text(point.get(QualityDailyStats::getTotalPassed)),
                text(point.get(QualityDailyStats::getTotalFailed)),
                text(point.get(QualityDailyStats::getPassRate)),
                text(point.get(QualityDailyStats::getNewDefects)),
                text(point.get(QualityDailyStats::getResolvedDefects)),
                text(point.get(QualityDailyStats::getAutoCases)),
                text(point.get(QualityDailyStats::getManualCases)),
                text(point.get(QualityDailyStats::getHybridCases)));
    }

    /**
     * 合并表头与数据行
     *
     * @param headers 表头
     * @param rows    数据行
     * @return 含表头的完整行
     */
    private List<List<String>> joinWithHeader(List<String> headers, List<List<String>> rows) {
        List<List<String>> all = new ArrayList<>(rows.size() + 1);
        all.add(headers);
        all.addAll(rows);
        return all;
    }

    /**
     * 空值转空串
     *
     * @param value 原始值
     * @return 文本值
     */
    private String text(Object value) {
        return Objects.isNull(value) ? "" : String.valueOf(value);
    }

    /**
     * 规范文件名
     *
     * @param value 原始名称
     * @return 安全文件名
     */
    private String safeFileName(String value) {
        String safe = Objects.isNull(value) || value.isBlank()
                ? "report" : value.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return safe.isEmpty() ? "report" : safe;
    }
}
