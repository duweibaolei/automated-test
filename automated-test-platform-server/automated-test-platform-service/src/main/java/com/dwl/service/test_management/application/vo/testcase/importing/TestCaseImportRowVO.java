package com.dwl.service.test_management.application.vo.testcase.importing;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.common.enums.testmanagement.CaseConflictType;
import com.dwl.common.enums.testmanagement.CaseImportRowStatus;
import com.dwl.service.test_management.application.dto.TestCaseImportRow;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;

/**
 * 用例导入行结果视图
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TestCaseImportRow.class, includeSuperclass = false,
        exclude = {"priority", "description", "steps", "assertions"})
@Schema(description = "用例导入行结果视图")
public class TestCaseImportRowVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 行状态：VALID/SUGGEST_UPDATE/DUPLICATE_AUTO/INVALID
     */
    @Schema(description = "行状态：VALID/SUGGEST_UPDATE/DUPLICATE_AUTO/INVALID",
            implementation = CaseImportRowStatus.class)
    private CaseImportRowStatus status;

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
}
