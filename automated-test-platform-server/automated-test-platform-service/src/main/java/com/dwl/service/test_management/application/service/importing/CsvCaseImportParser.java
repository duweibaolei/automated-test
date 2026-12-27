package com.dwl.service.test_management.application.service.importing;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.service.test_management.application.dto.TestCaseImportRow;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import com.dwl.service.test_management.application.service.importing.CsvRecordReader.CsvRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.ASSERTION_SEPARATOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.IMPORT_CSV_HEADER;

/**
 * CSV 用例导入解析器
 * <p>
 * 读取 fixed 表头 CSV 并逐行组装用例导入行，单行失败通过行内错误收集，不中断其他行
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class CsvCaseImportParser {

    /**
     * 解析 CSV 文本
     *
     * @param text 文本内容
     * @return 行解析结果
     */
    public List<TestCaseImportRow> parse(String text) {
        List<CsvRecord> records = new CsvRecordReader(text).read();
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
            TestCaseImportRowValidator.validate(row);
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
        if (fields.size() != IMPORT_CSV_HEADER.size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "CSV 表头必须为：" + String.join(",", IMPORT_CSV_HEADER));
        }
        for (int index = 0; index < IMPORT_CSV_HEADER.size(); index++) {
            if (!IMPORT_CSV_HEADER.get(index).equalsIgnoreCase(fields.get(index))) {
                throw new BusinessException(ErrorCode.BAD_REQUEST,
                        "CSV 表头必须为：" + String.join(",", IMPORT_CSV_HEADER));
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
                    new TypeReference<>() {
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
                .filter(StringUtils::isNotNull)
                .toList();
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
}