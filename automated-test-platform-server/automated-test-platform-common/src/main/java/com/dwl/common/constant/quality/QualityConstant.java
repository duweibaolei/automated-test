package com.dwl.common.constant.quality;

import java.math.BigDecimal;
import java.util.List;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 质量报告常量
 * <p>
 * 统一维护缺陷与报告编号、报告维度兜底值、比率计算规则、链路阈值和报告导出固定值。
 *
 * @Author ByDWL
 */
public final class QualityConstant {

    /**
     * 缺陷编号前缀
     */
    public static final String DEFECT_NO_PREFIX = "BUG-";
    /**
     * 测试报告编号前缀
     */
    public static final String REPORT_NO_PREFIX = "RPT-";
    /**
     * 报告维度中未指定环境的哨兵 ID
     */
    public static final long UNSPECIFIED_ENV_ID = 0L;
    /**
     * 报告维度中未知浏览器类型
     */
    public static final String UNKNOWN_BROWSER_TYPE = "unknown";
    /**
     * 比率计算的百分比基数
     */
    public static final BigDecimal PERCENT_BASE = BigDecimal.valueOf(100);
    /**
     * 比率与通过率保留的小数位
     */
    public static final int RATE_SCALE = 2;
    /**
     * 缺陷严重等级不合法提示
     */
    public static final String INVALID_SEVERITY_MESSAGE = "严重等级不合法";
    /**
     * 报告导出格式：CSV
     */
    public static final String FORMAT_CSV = "csv";
    /**
     * 报告导出格式：Excel
     */
    public static final String FORMAT_EXCEL = "excel";
    /**
     * 报告导出目标：报告
     */
    public static final String EXPORT_TARGET_REPORT = "report";
    /**
     * 报告导出目标：趋势
     */
    public static final String EXPORT_TARGET_TREND = "trend";
    /**
     * 健康链路阈值
     */
    public static final BigDecimal LINK_HEALTHY_THRESHOLD = BigDecimal.valueOf(95);
    /**
     * 风险链路阈值
     */
    public static final BigDecimal LINK_RISK_THRESHOLD = BigDecimal.valueOf(80);
    /**
     * 质量趋势最大查询天数
     */
    public static final int TREND_MAX_DAYS = 90;
    /**
     * Excel 工作表名称最大长度
     */
    public static final int MAX_SHEET_NAME_LENGTH = 31;
    /**
     * 报告生成最大尝试次数
     */
    public static final int MAX_GENERATION_ATTEMPTS = 3;
    /**
     * 根因分析置信度上限
     */
    public static final int ROOT_CAUSE_MAX_CONFIDENCE = 100;
    /**
     * 根因修复建议拼接分隔符
     */
    public static final String ROOT_CAUSE_SUGGESTION_JOINER = "；";
    /**
     * 报告导出文件名日期格式
     */
    public static final String EXPORT_FILE_DATE_PATTERN = "yyyyMMdd";
    /**
     * 报告导出概览表头
     */
    public static final List<String> EXPORT_SUMMARY_HEADERS = List.of("指标", "值");
    /**
     * 报告导出失败用例表头
     */
    public static final List<String> EXPORT_FAILED_CASE_HEADERS = List.of(
            "用例编号", "用例名称", "执行状态", "失败步骤", "错误信息", "截图");
    /**
     * 报告导出质量趋势表头
     */
    public static final List<String> EXPORT_TREND_HEADERS = List.of(
            "日期", "环境ID", "环境名称", "浏览器", "总用例数", "执行记录数", "通过数", "失败数",
            "通过率(%)", "新增缺陷", "解决缺陷", "自动用例", "手动用例", "混合用例");
    /**
     * 报告导出文件名后缀
     */
    public static final String EXPORT_REPORT_FILE_SUFFIX = "-report.";
    /**
     * 质量趋势导出文件名前缀
     */
    public static final String EXPORT_TREND_FILE_PREFIX = "quality-trend-";

    private QualityConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}