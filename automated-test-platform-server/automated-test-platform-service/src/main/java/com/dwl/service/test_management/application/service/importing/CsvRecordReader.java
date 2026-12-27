package com.dwl.service.test_management.application.service.importing;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;

import java.util.ArrayList;
import java.util.List;

/**
 * CSV 记录读取器
 * <p>
 * RFC4180 风格：支持引号内逗号与换行、双引号转义，允许空行
 *
 * @Author ByDWL
 */
public class CsvRecordReader {

    /** CSV 原文 */
    private final String text;
    /** 已解析的 CSV 记录 */
    private final List<CsvRecord> records = new ArrayList<>();
    /** 当前记录已解析字段 */
    private final List<String> fields = new ArrayList<>();
    /** 当前字段缓冲 */
    private final StringBuilder field = new StringBuilder();
    /** 是否处于引号内 */
    private boolean inQuotes;
    /** 当前物理行号 */
    private int line = 1;
    /** 当前记录起始行号 */
    private int recordStartLine = 1;
    /** 当前读取下标 */
    private int index;

    /**
     * 创建 CSV 记录读取器
     *
     * @param text 文本内容
     */
    public CsvRecordReader(String text) {
        this.text = text;
    }

    /**
     * 读取 CSV 记录
     *
     * @return CSV 记录列表
     */
    public List<CsvRecord> read() {
        while (index < text.length()) {
            char current = text.charAt(index);
            if (inQuotes) {
                consumeQuoted(current);
            } else {
                consumeUnquoted(current);
            }
        }
        finishRecord();
        return records;
    }

    /**
     * 处理引号内字符
     *
     * @param current 当前字符
     */
    private void consumeQuoted(char current) {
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
    }

    /**
     * 处理引号外字符
     *
     * @param current 当前字符
     */
    private void consumeUnquoted(char current) {
        if (current == '"') {
            inQuotes = true;
            index++;
            return;
        }
        if (current == ',') {
            fields.add(field.toString());
            field.setLength(0);
            index++;
            return;
        }
        if (current == '\r' || current == '\n') {
            finishLine(current);
            return;
        }
        field.append(current);
        index++;
    }

    /**
     * 结束当前 CSV 行并登记记录
     *
     * @param current 行结束字符
     */
    private void finishLine(char current) {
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
    }

    /**
     * 校验引号闭合并登记末尾残留字段
     */
    private void finishRecord() {
        if (inQuotes) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "CSV 引号未闭合");
        }
        if (!field.isEmpty() || !fields.isEmpty()) {
            fields.add(field.toString());
            records.add(new CsvRecord(recordStartLine, List.copyOf(fields)));
        }
    }

    /**
     * CSV 记录
     *
     * @param startLine 起始行号
     * @param fields    字段列表
     */
    public record CsvRecord(int startLine, List<String> fields) {
    }
}