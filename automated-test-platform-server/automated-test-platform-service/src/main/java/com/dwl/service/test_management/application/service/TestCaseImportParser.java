package com.dwl.service.test_management.application.service;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.testmanagement.CasePriority;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.service.test_management.application.dto.TestCaseImportParseResult;
import com.dwl.service.test_management.application.dto.TestCaseImportRow;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportTemplateVO;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static com.dwl.common.constant.CommonConstant.CSV_CONTENT_TYPE;
import static com.dwl.common.constant.CommonConstant.JSON_CONTENT_TYPE;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.*;

/**
 * 外部用例导入解析器
 * <p>
 * 只支持 JSON 与 CSV，不依赖第三方表格库。JSON 为用例对象数组；CSV 表头固定为
 * caseName，moduleName，priority，description，steps，assertions，其中 steps 是 JSON 数组
 * 字符串，assertions 用竖线分隔。解析器负责逐行校验，单行失败不影响其他行
 *
 * @Author ByDWL
 */
@Component
@Schema(description = """
        外部用例导入解析器
        
        只支持 JSON 与 CSV，不依赖第三方表格库。JSON 为用例对象数组；CSV 表头固定为caseName，moduleName，priority，description，steps，assertions，其中 steps 是 JSON 数组字符串，assertions 用竖线分隔。解析器负责逐行校验，单行失败不影响其他行
        """)
public class TestCaseImportParser {

    /**
     * CSV 固定表头
     *
     */
    private static final List<String> CSV_HEADER = List.of(
            "caseName", "moduleName", "priority", "description", "steps", "assertions");

    /**
     * CSV 模板内容，含 UTF-8 BOM
     *
     */
    private static final String CSV_TEMPLATE = UTF8_BOM
            + "caseName,moduleName,priority,description,steps,assertions\n"
            + "用户登录-正常流程,用户中心,P1,验证登录主流程,"
            + "\"[{\"\"action\"\":\"\"navigate\"\",\"\"target\"\":\"\"https://example.com/login\"\"},"
            + "{\"\"action\"\":\"\"fill\"\",\"\"target\"\":\"\"#username\"\",\"\"value\"\":\"\"admin\"\"}]\","
            + "登录成功|跳转到首页\n";

    /**
     * JSON 模板内容
     *
     */
    private static final String JSON_TEMPLATE = """
            [
              {
                "caseName": "用户登录-正常流程",
                "moduleName": "用户中心",
                "priority": "P1",
                "description": "验证登录主流程",
                "steps": [
                  {"action": "navigate", "target": "https://example.com/login"},
                  {"action": "fill", "target": "#username", "value": "admin"}
                ],
                "assertions": ["登录成功", "跳转到首页"]
              }
            ]
            """;

    /**
     * 解析导入文件
     *
     * @param content  文件内容
     * @param fileName 原文件名，用于按扩展名识别格式
     * @param format   显式格式，为空时按扩展名识别
     * @return 解析结果
     */
    public TestCaseImportParseResult parse(byte[] content, String fileName, String format) {
        String text = decode(content);
        String resolvedFormat = resolveFormat(fileName, format);
        List<TestCaseImportRow> rows = FORMAT_CSV.equals(resolvedFormat)
                ? parseCsv(text) : parseJson(text);
        if (rows.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "导入文件没有可导入的数据行");
        }
        if (rows.size() > MAX_IMPORT_ROWS) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "单次最多导入 " + MAX_IMPORT_ROWS + " 行");
        }
        return new TestCaseImportParseResult(resolvedFormat, rows);
    }

    /**
     * 构建导入模板
     *
     * @param format 模板格式 csv/json，为空时默认 csv
     * @return 模板视图
     */
    public TestCaseImportTemplateVO buildTemplate(String format) {
        String resolvedFormat = StringUtils.isNotNull(format) ? normalizeFormat(format) : FORMAT_CSV;
        if (FORMAT_JSON.equals(resolvedFormat)) {
            return new TestCaseImportTemplateVO("case-import-template.json",
                    JSON_CONTENT_TYPE, JSON_TEMPLATE.getBytes(StandardCharsets.UTF_8));
        }
        return new TestCaseImportTemplateVO("case-import-template.csv",
                CSV_CONTENT_TYPE, CSV_TEMPLATE.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 解码文件内容并去除 BOM
     *
     * @param content 文件内容
     * @return 文本内容
     */
    private String decode(byte[] content) {
        if (Objects.isNull(content) || content.length == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "导入文件为空");
        }
        String text = new String(content, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        if (!StringUtils.isNotNull(text)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "导入文件为空");
        }
        return text;
    }

    /**
     * 识别文件格式
     *
     * @param fileName 文件名
     * @param format   显式格式
     * @return csv 或 json
     */
    private String resolveFormat(String fileName, String format) {
        if (StringUtils.isNotNull(format)) {
            return normalizeFormat(format);
        }
        String name = Objects.isNull(fileName) ? "" : fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            return FORMAT_CSV;
        }
        if (name.endsWith(".json")) {
            return FORMAT_JSON;
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的文件格式，仅支持 CSV 或 JSON");
    }

    /**
     * 规范化显式格式
     *
     * @param format 显式格式
     * @return csv 或 json
     */
    private String normalizeFormat(String format) {
        String normalized = format.trim().toLowerCase(Locale.ROOT);
        if (!FORMAT_CSV.equals(normalized) && !FORMAT_JSON.equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的格式，仅支持 CSV 或 JSON");
        }
        return normalized;
    }

    /**
     * 解析 CSV
     *
     * @param text 文本内容
     * @return 行解析结果
     */
    private List<TestCaseImportRow> parseCsv(String text) {
        List<CsvRecord> records = readCsvRecords(text);
        if (records.isEmpty()) {
            return List.of();
        }
        validateHeader(records.get(0));
        List<TestCaseImportRow> rows = new ArrayList<>();
        for (int index = 1; index < records.size(); index++) {
            CsvRecord record = records.get(index);
            if (isBlankRecord(record)) {
                continue;
            }
            List<String> fields = record.fields();
            TestCaseImportRow row = TestCaseImportRow.builder()
                    .rowNo(record.startLine())
                    .caseName(field(fields, 0))
                    .moduleName(field(fields, 1))
                    .priority(field(fields, 2))
                    .description(field(fields, 3))
                    .build();
            row.getSteps().addAll(parseCsvSteps(field(fields, 4), row));
            row.getAssertions().addAll(parseCsvAssertions(field(fields, 5)));
            validateRow(row);
            rows.add(row);
        }
        return rows;
    }

    /**
     * 校验 CSV 表头
     *
     * @param header 表头记录
     */
    private void validateHeader(CsvRecord header) {
        List<String> fields = header.fields().stream().map(String::trim).toList();
        if (fields.size() != CSV_HEADER.size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "CSV 表头必须为：" + String.join(",", CSV_HEADER));
        }
        for (int index = 0; index < CSV_HEADER.size(); index++) {
            if (!CSV_HEADER.get(index).equalsIgnoreCase(fields.get(index))) {
                throw new BusinessException(ErrorCode.BAD_REQUEST,
                        "CSV 表头必须为：" + String.join(",", CSV_HEADER));
            }
        }
    }

    /**
     * 解析 CSV 的步骤列
     *
     * @param raw 原始值
     * @param row 目标行
     * @return 步骤列表
     */
    private List<AiGeneratedStep> parseCsvSteps(String raw, TestCaseImportRow row) {
        if (!StringUtils.isNotNull(raw)) {
            return List.of();
        }
        try {
            List<AiGeneratedStep> steps = JsonUtils.defaultMapper().readValue(raw,
                    new TypeReference<List<AiGeneratedStep>>() {
                    });
            return Objects.isNull(steps) ? List.of() : steps;
        } catch (Exception exception) {
            row.addError("steps 必须是合法的 JSON 数组");
            return List.of();
        }
    }

    /**
     * 解析 CSV 的断言列
     *
     * @param raw 原始值
     * @return 断言列表
     */
    private List<String> parseCsvAssertions(String raw) {
        if (!StringUtils.isNotNull(raw)) {
            return List.of();
        }
        return Arrays.stream(raw.split("\\" + ASSERTION_SEPARATOR, -1))
                .map(String::trim)
                .filter(value -> StringUtils.isNotNull(value))
                .toList();
    }

    /**
     * 解析 JSON
     *
     * @param text 文本内容
     * @return 行解析结果
     */
    private List<TestCaseImportRow> parseJson(String text) {
        JsonNode root;
        try {
            root = JsonUtils.defaultMapper().readTree(text);
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "JSON 解析失败，请检查文件格式");
        }
        if (Objects.isNull(root) || !root.isArray()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "JSON 根节点必须是数组");
        }
        List<TestCaseImportRow> rows = new ArrayList<>();
        int rowNo = 0;
        for (JsonNode node : root) {
            rowNo++;
            TestCaseImportRow row = TestCaseImportRow.builder()
                    .rowNo(rowNo)
                    .caseName(text(node, "caseName"))
                    .moduleName(text(node, "moduleName"))
                    .priority(text(node, "priority"))
                    .description(text(node, "description"))
                    .build();
            if (!node.isObject()) {
                row.addError("数据行必须是 JSON 对象");
                rows.add(row);
                continue;
            }
            parseJsonSteps(node.get("steps"), row);
            parseJsonAssertions(node.get("assertions"), row);
            validateRow(row);
            rows.add(row);
        }
        return rows;
    }

    /**
     * 解析 JSON 步骤数组
     *
     * @param stepsNode 步骤节点
     * @param row       目标行
     */
    private void parseJsonSteps(JsonNode stepsNode, TestCaseImportRow row) {
        if (Objects.isNull(stepsNode) || stepsNode.isNull()) {
            return;
        }
        if (!stepsNode.isArray()) {
            row.addError("steps 必须是数组");
            return;
        }
        int stepNo = 0;
        for (JsonNode stepNode : stepsNode) {
            stepNo++;
            if (!stepNode.isObject()) {
                row.addError("第 " + stepNo + " 步必须是 JSON 对象");
                continue;
            }
            row.getSteps().add(AiGeneratedStep.builder()
                    .action(text(stepNode, "action"))
                    .target(text(stepNode, "target"))
                    .value(text(stepNode, "value"))
                    .build());
        }
    }

    /**
     * 解析 JSON 断言数组
     *
     * @param assertionsNode 断言节点
     * @param row            目标行
     */
    private void parseJsonAssertions(JsonNode assertionsNode, TestCaseImportRow row) {
        if (Objects.isNull(assertionsNode) || assertionsNode.isNull()) {
            return;
        }
        if (!assertionsNode.isArray()) {
            row.addError("assertions 必须是数组");
            return;
        }
        for (JsonNode assertionNode : assertionsNode) {
            if (Objects.isNull(assertionNode) || assertionNode.isNull()) {
                continue;
            }
            row.getAssertions().add(assertionNode.asString(""));
        }
    }

    /**
     * 行级字段校验
     *
     * @param row 目标行
     */
    private void validateRow(TestCaseImportRow row) {
        if (!StringUtils.isNotNull(row.getCaseName())) {
            row.addError("caseName 不能为空");
        }
        if (!StringUtils.isNotNull(row.getModuleName())) {
            row.addError("moduleName 不能为空");
        }
        if (!StringUtils.isNotNull(row.getPriority())) {
            row.setPriority(CasePriority.P2.getCode());
        } else if (!CasePriority.exists(row.getPriority())) {
            row.addError("priority 仅支持 P0/P1/P2");
        }
        int stepNo = 0;
        for (AiGeneratedStep step : row.getSteps()) {
            stepNo++;
            if (!StringUtils.isNotNull(step.getAction())) {
                row.addError("第 " + stepNo + " 步缺少 action");
            }
        }
    }

    /**
     * 读取 CSV 记录
     * <p>
     * RFC4180 风格：支持引号内逗号与换行、双引号转义，允许空行
     *
     * @param text 文本内容
     * @return CSV 记录
     */
    private List<CsvRecord> readCsvRecords(String text) {
        List<CsvRecord> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        int line = 1;
        int recordStartLine = 1;
        int index = 0;
        while (index < text.length()) {
            char current = text.charAt(index);
            if (inQuotes) {
                if (current == '"') {
                    if (index + 1 < text.length() && text.charAt(index + 1) == '"') {
                        field.append('"');
                        index++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    if (current == '\n') {
                        line++;
                    }
                    field.append(current);
                }
                index++;
                continue;
            }
            if (current == '"') {
                inQuotes = true;
                index++;
                continue;
            }
            if (current == ',') {
                fields.add(field.toString());
                field.setLength(0);
                index++;
                continue;
            }
            if (current == '\r' || current == '\n') {
                fields.add(field.toString());
                field.setLength(0);
                records.add(new CsvRecord(recordStartLine, List.copyOf(fields)));
                fields.clear();
                if (current == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                    index++;
                }
                line++;
                recordStartLine = line;
                index++;
                continue;
            }
            field.append(current);
            index++;
        }
        if (inQuotes) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "CSV 引号未闭合");
        }
        if (field.length() > 0 || !fields.isEmpty()) {
            fields.add(field.toString());
            records.add(new CsvRecord(recordStartLine, List.copyOf(fields)));
        }
        return records;
    }

    /**
     * 判断 CSV 记录是否为空行
     *
     * @param record CSV 记录
     * @return 全部字段为空返回 true
     */
    private boolean isBlankRecord(CsvRecord record) {
        return record.fields().stream().allMatch(field -> !StringUtils.isNotNull(field));
    }

    /**
     * 安全读取字段
     *
     * @param fields 字段列表
     * @param index  下标
     * @return 去空格字段值，缺失时返回 null
     */
    private String field(List<String> fields, int index) {
        if (index >= fields.size()) {
            return null;
        }
        String value = fields.get(index);
        if (Objects.isNull(value)) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 读取 JSON 文本字段
     *
     * @param node  JSON 节点
     * @param field 字段名
     * @return 去空格文本，缺失时返回 null
     */
    private String text(JsonNode node, String field) {
        if (Objects.isNull(node) || !node.hasNonNull(field)) {
            return null;
        }
        String value = node.get(field).asString("");
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * CSV 物理记录
     *
     * @param startLine 起始行号
     * @param fields    字段列表
     */
    private record CsvRecord(int startLine, List<String> fields) {
    }
}
