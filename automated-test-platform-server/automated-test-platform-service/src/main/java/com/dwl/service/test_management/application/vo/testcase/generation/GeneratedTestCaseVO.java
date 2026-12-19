package com.dwl.service.test_management.application.vo.testcase.generation;

import com.dwl.common.enums.testmanagement.CaseConflictType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI 生成用例视图
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@Schema(description = "AI 生成用例视图")
public class GeneratedTestCaseVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID，仅确认落库后有值
     */
    @Schema(description = "用例 ID，仅确认落库后有值")
    private String id;

    /**
     * 用例编号，仅确认落库后有值
     */
    @Schema(description = "用例编号，仅确认落库后有值")
    private String caseNo;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String name;

    /**
     * 是否为同名重复草稿
     */
    @Schema(description = "是否为同名重复草稿",
            example = "false")
    private boolean duplicate;

    /**
     * 冲突类型：NONE/DUPLICATE_AUTO/SUGGEST_UPDATE
     */
    @Schema(description = "冲突类型：NONE/DUPLICATE_AUTO/SUGGEST_UPDATE",
            implementation = CaseConflictType.class)
    private CaseConflictType conflictType;

    /**
     * 冲突时命中的已有用例 ID
     */
    @Schema(description = "冲突时命中的已有用例 ID")
    private String existingCaseId;

    /**
     * 冲突时已有用例的来源
     */
    @Schema(description = "冲突时已有用例的来源",
            example = "hybrid")
    private String existingSource;

    /**
     * 冲突时已有用例的版本号
     */
    @Schema(description = "冲突时已有用例的版本号")
    private Integer existingVersion;

    /**
     * 测试步骤
     */
    @Schema(description = "测试步骤")
    private List<GeneratedStepVO> steps;

    /**
     * 断言列表
     */
    @Schema(description = "断言列表")
    private List<String> assertions;
}
