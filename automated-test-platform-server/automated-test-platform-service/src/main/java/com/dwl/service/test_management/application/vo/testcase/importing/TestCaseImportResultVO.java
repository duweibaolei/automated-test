package com.dwl.service.test_management.application.vo.testcase.importing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 用例导入结果视图
 * <p>
 * 预览与落库共用同一结构：预览时 createdIds 为空，落库时返回实际写入的用例 ID
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        用例导入结果视图
        
        预览与落库共用同一结构：预览时 createdIds 为空，落库时返回实际写入的用例 ID
        """)
public class TestCaseImportResultVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 文件格式：csv/json
     */
    @Schema(description = "文件格式：csv/json",
            example = "csv")
    private String format;

    /**
     * 解析出的总行数
     */
    @Schema(description = "解析出的总行数",
            example = "10")
    private int totalCount;

    /**
     * 可写入的有效行数
     */
    @Schema(description = "可写入的有效行数",
            example = "6")
    private int validCount;

    /**
     * 同名冲突行数 (建议更新与自动重复)
     */
    @Schema(description = "同名冲突行数 (建议更新与自动重复)",
            example = "2")
    private int duplicateCount;

    /**
     * 行级校验失败数
     */
    @Schema(description = "行级校验失败数",
            example = "2")
    private int invalidCount;

    /**
     * 逐行结果
     */
    @Schema(description = "逐行结果")
    private List<TestCaseImportRowVO> rows;

    /**
     * 实际写入的用例 ID 列表，预览时为空
     */
    @Schema(description = "实际写入的用例 ID 列表，预览时为空")
    private List<String> createdIds;
}
