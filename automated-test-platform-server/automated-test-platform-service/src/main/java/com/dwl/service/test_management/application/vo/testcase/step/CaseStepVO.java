package com.dwl.service.test_management.application.vo.testcase.step;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.test_management.entity.CaseStep;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 用例步骤视图对象
 * <p>
 * 供用例详情与 AI 建议合并对比展示当前步骤
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = CaseStep.class, includeSuperclass = false)
@Schema(description = """
        用例步骤视图对象
        
        供用例详情与 AI 建议合并对比展示当前步骤
        """)
public class CaseStepVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 步骤 ID
     */
    @Schema(description = "步骤 ID",
            example = "1")
    private Long id;
}
