package com.dwl.service.test_management.application.service;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.service.test_management.application.dto.TestCaseImportParseResult;
import com.dwl.service.test_management.application.dto.TestCaseImportRow;
import com.dwl.service.test_management.application.service.importing.CsvCaseImportParser;
import com.dwl.service.test_management.application.service.importing.JsonCaseImportParser;
import com.dwl.service.test_management.application.vo.testcase.importing.TestCaseImportTemplateVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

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
@Slf4j
@Component
@RequiredArgsConstructor
public class TestCaseImportParser {

    /** 协作依赖：{@link CsvCaseImportParser} */
    private final CsvCaseImportParser csvCaseImportParser;
    /** 协作依赖：{@link JsonCaseImportParser} */
    private final JsonCaseImportParser jsonCaseImportParser;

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
                ? csvCaseImportParser.parse(text) : jsonCaseImportParser.parse(text);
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
                    JSON_CONTENT_TYPE, IMPORT_JSON_TEMPLATE.getBytes(StandardCharsets.UTF_8));
        }
        return new TestCaseImportTemplateVO("case-import-template.csv",
                CSV_CONTENT_TYPE, IMPORT_CSV_TEMPLATE.getBytes(StandardCharsets.UTF_8));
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
}