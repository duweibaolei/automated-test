package com.dwl.service.quality.application.export;

import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.CSV_LINE_SEPARATOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.UTF8_BOM;

/**
 * 表格导出写入器
 * <p>
 * 将二维表格写成 CSV 或 Excel 2003 SpreadsheetML 字节流，不依赖第三方导出库；
 * CSV 输出带 UTF-8 BOM 并做公式注入防护，Excel 输出做 XML 转义
 *
 * @Author ByDWL
 */
@Component
@Schema(description = """
        表格导出写入器
        
        将二维表格写成 CSV 或 Excel 2003 SpreadsheetML 字节流，不依赖第三方导出库；CSV 输出带 UTF-8 BOM 并做公式注入防护，Excel 输出做 XML 转义
        """)
public class TabularExportWriter {

    /**
     * Excel 工作表名称最大长度
     */
    private static final int MAX_SHEET_NAME_LENGTH = 31;

    /**
     * 写出 CSV 内容
     *
     * @param rows 行数据，空行用于分隔不同表格
     * @return CSV 字节内容
     */
    public byte[] csv(List<List<String>> rows) {
        StringBuilder content = new StringBuilder(UTF8_BOM);
        for (List<String> row : rows) {
            if (Objects.isNull(row) || row.isEmpty()) {
                content.append(CSV_LINE_SEPARATOR);
                continue;
            }
            for (int index = 0; index < row.size(); index++) {
                if (index > 0) {
                    content.append(',');
                }
                content.append(csvCell(row.get(index)));
            }
            content.append(CSV_LINE_SEPARATOR);
        }
        return content.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 写出 Excel 2003 XML 内容
     *
     * @param sheets 工作表列表
     * @return Excel XML 字节内容
     */
    public byte[] excel(List<Sheet> sheets) {
        StringBuilder xml = new StringBuilder(1024);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<?mso-application progid=\"Excel.Sheet\"?>\n");
        xml.append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\" ")
                .append("xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">");
        for (Sheet sheet : sheets) {
            xml.append("<Worksheet ss:Name=\"").append(xmlText(safeSheetName(sheet.name())))
                    .append("\"><Table>");
            appendExcelRow(xml, sheet.headers());
            for (List<String> row : sheet.rows()) {
                appendExcelRow(xml, row);
            }
            xml.append("</Table></Worksheet>");
        }
        xml.append("</Workbook>");
        return xml.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 追加一行 Excel 单元格
     *
     * @param xml XML 缓冲
     * @param row 行数据
     */
    private void appendExcelRow(StringBuilder xml, List<String> row) {
        xml.append("<Row>");
        if (Objects.nonNull(row)) {
            for (String cell : row) {
                xml.append("<Cell><Data ss:Type=\"String\">")
                        .append(xmlText(cell))
                        .append("</Data></Cell>");
            }
        }
        xml.append("</Row>");
    }

    /**
     * 转义 CSV 单元格
     *
     * @param value 原始值
     * @return 转义后的单元格
     */
    private String csvCell(String value) {
        if (Objects.isNull(value)) {
            return "";
        }
        String text = value;
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0
                || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    /**
     * 转义 XML 文本并剔除非法控制字符
     *
     * @param value 原始值
     * @return 转义后的文本
     */
    private String xmlText(String value) {
        if (Objects.isNull(value)) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(value.length());
        for (char character : value.toCharArray()) {
            switch (character) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&apos;");
                default -> {
                    if (character >= 0x20 || character == '\t' || character == '\n' || character == '\r') {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.toString();
    }

    /**
     * 规范工作表名称
     *
     * @param name 原始名称
     * @return 合法的工作表名称
     */
    private String safeSheetName(String name) {
        String safe = Objects.isNull(name) ? "" : name.replaceAll("[\\\\/:*?\\[\\]]", "_").trim();
        if (safe.isEmpty()) {
            safe = "Sheet";
        }
        return safe.length() > MAX_SHEET_NAME_LENGTH ? safe.substring(0, MAX_SHEET_NAME_LENGTH) : safe;
    }

    /**
     * 工作表数据
     *
     * @param name    工作表名称
     * @param headers 表头
     * @param rows    数据行
     */
    public record Sheet(String name, List<String> headers, List<List<String>> rows) {
    }
}
