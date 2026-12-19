package com.dwl.service.test_management.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 用例导入解析结果
 * <p>
 * 包含识别出的文件格式与逐行解析结果
 *
 * @Author ByDWL
 */
@Data
@AllArgsConstructor
@Schema(description = """
        用例导入解析结果
        
        包含识别出的文件格式与逐行解析结果
        """)
public class TestCaseImportParseResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 文件格式：csv/json
     *
     */
    private String format;

    /**
     * 逐行解析结果
     *
     */
    private List<TestCaseImportRow> rows;
}
