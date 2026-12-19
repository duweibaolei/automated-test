package com.dwl.service.test_management.application.vo.testcase;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.service.test_management.application.vo.testcase.step.CaseStepVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.util.List;

/**
 * 测试用例详情视图对象
 * <p>
 * 在用例基本信息之外附带覆盖范围清单
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TestCase.class, includeSuperclass = false,
        exclude = {"generationSource", "projectId", "versionId", "steps", "versions",
                "tagRelations", "linkRelations", "analysisRelations", "scopeRelations"})
@Schema(description = """
        测试用例详情视图对象
        
        在用例基本信息之外附带覆盖范围清单
        """)
public class TestCaseDetailVO extends TestCaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 覆盖范围列表
     */
    @Schema(description = "覆盖范围列表")
    private List<CaseScopeRelationVO> scopeRelations;

    /**
     * 步骤列表，按步骤顺序返回
     */
    @Schema(description = "步骤列表，按步骤顺序返回")
    private List<CaseStepVO> steps;
}
