package com.dwl.common.enums.quality.report;

import com.dwl.common.constant.CommonConstant;
import com.dwl.common.constant.quality.QualityConstant;
import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 报告导出格式枚举
 * <p>
 * 仅支持 CSV 与 Excel(SpreadsheetML 2003)，不引入额外导出依赖；不支持 PDF。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        报告导出格式枚举
        
        仅支持 CSV 与 Excel(SpreadsheetML 2003)，不引入额外导出依赖，不支持 PDF。
        """)
public enum ReportExportFormat implements CodedEnum {

    /**
     * CSV 文本
     */
    CSV(QualityConstant.FORMAT_CSV, "CSV 文本", CommonConstant.CSV_CONTENT_TYPE, "csv"),
    /**
     * Excel 2003 XML 表格
     */
    EXCEL(QualityConstant.FORMAT_EXCEL, "Excel 2003 XML 表格", "application/vnd.ms-excel", "xls");

    /**
     * 格式编码
     */
    @Schema(description = "格式编码")
    private final String code;

    /**
     * 格式描述
     */
    @Schema(description = "格式描述")
    private final String description;

    /**
     * 响应内容类型
     */
    @Schema(description = "响应内容类型")
    private final String contentType;

    /**
     * 文件扩展名
     */
    @Schema(description = "文件扩展名")
    private final String extension;

    /**
     * 按编码解析格式，忽略大小写
     *
     * @param code 格式编码
     * @return 匹配的格式，不支持时返回 null
     */
    public static ReportExportFormat of(String code) {
        if (Objects.isNull(code)) {
            return null;
        }
        for (ReportExportFormat format : values()) {
            if (format.code.equalsIgnoreCase(code.trim())) {
                return format;
            }
        }
        return null;
    }

    /**
     * 根据编码获取枚举，忽略大小写
     *
     * @param code 格式编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ReportExportFormat fromCode(String code) {
        return of(code);
    }
}