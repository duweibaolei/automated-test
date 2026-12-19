package com.dwl.service.quality.application.export;

import com.dwl.common.constant.CommonConstant;
import com.dwl.common.constant.quality.QualityConstant;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

/**
 * 报告导出格式
 * <p>
 * 仅支持 CSV 与 Excel(SpreadsheetML 2003)，不引入额外导出依赖；不支持 PDF
 *
 * @Author ByDWL
 */
@Schema(description = """
        报告导出格式
        
        仅支持 CSV 与 Excel(SpreadsheetML 2003)，不引入额外导出依赖；不支持 PDF
        """)
public enum ExportFormat {

    /**
     * CSV 文本
     */
    CSV(QualityConstant.FORMAT_CSV, CommonConstant.CSV_CONTENT_TYPE, "csv"),

    /**
     * Excel 2003 XML 表格
     */
    EXCEL(QualityConstant.FORMAT_EXCEL, "application/vnd.ms-excel", "xls");

    private final String code;
    private final String contentType;
    private final String extension;

    ExportFormat(String code, String contentType, String extension) {
        this.code = code;
        this.contentType = contentType;
        this.extension = extension;
    }

    /**
     * 按编码解析格式，忽略大小写
     *
     * @param code 格式编码
     * @return 匹配的格式，不支持时返回 null
     */
    public static ExportFormat of(String code) {
        if (Objects.isNull(code)) {
            return null;
        }
        for (ExportFormat format : values()) {
            if (format.code.equalsIgnoreCase(code.trim())) {
                return format;
            }
        }
        return null;
    }

    /**
     * 获取格式编码
     *
     * @return 格式编码
     */
    public String getCode() {
        return code;
    }

    /**
     * 获取响应内容类型
     *
     * @return 内容类型
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * 获取文件扩展名
     *
     * @return 扩展名
     */
    public String getExtension() {
        return extension;
    }
}
