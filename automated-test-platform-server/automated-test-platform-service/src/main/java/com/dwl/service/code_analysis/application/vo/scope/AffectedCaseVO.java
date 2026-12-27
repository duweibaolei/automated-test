package com.dwl.service.code_analysis.application.vo.scope;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.code_analysis.port.AffectedCaseRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 受影响用例视图对象
 * <p>
 * 关联 case_analysis_relation 与 test_case 已有字段，其中：
 * - 影响类型、处理状态来自 case_analysis_relation
 * - 自动化状态由 test_case.source 派生，推荐动作由影响类型与处理状态派生
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = AffectedCaseRecord.class, includeSuperclass = false,
        exclude = "caseSource")
@Schema(description = """
        受影响用例视图对象
        
        关联 case_analysis_relation 与 test_case 已有字段，其中：
        - 影响类型、处理状态来自 case_analysis_relation
        - 自动化状态由 test_case.source 派生，推荐动作由影响类型与处理状态派生
        """)
public class AffectedCaseVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 自动化状态
     */
    @Schema(description = "自动化状态",
            example = "automated")
    private String automationStatus;

    /**
     * 推荐动作
     */
    @Schema(description = "推荐动作",
            example = "update_case")
    private String recommendedAction;
}
