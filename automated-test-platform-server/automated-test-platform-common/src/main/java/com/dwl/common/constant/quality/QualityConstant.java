package com.dwl.common.constant.quality;


import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 质量报告常量
 * <p>
 * 统一维护缺陷与报告编号、报告维度兜底值和比率计算规则。
 *
 * @Author ByDWL
 */
@Schema(description = """
        质量报告常量
        
        统一维护缺陷与报告编号、报告维度兜底值和编号日期格式。
        """)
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
     * 业务链路分析状态：通过
     */
    public static final String LINK_STATUS_PASSED = "passed";
    /**
     * 业务链路分析状态：告警
     */
    public static final String LINK_STATUS_WARNING = "warning";
    /**
     * 业务链路分析状态：失败
     */
    public static final String LINK_STATUS_FAILED = "failed";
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

    private QualityConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
