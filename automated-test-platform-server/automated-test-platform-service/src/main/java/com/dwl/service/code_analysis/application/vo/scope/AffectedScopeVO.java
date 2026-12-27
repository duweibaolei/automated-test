package com.dwl.service.code_analysis.application.vo.scope;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 影响范围视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = AffectedScope.class, includeSuperclass = false,
        exclude = "changeType")
@Schema(description = "影响范围视图对象")
public class AffectedScopeVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 回归入选原因，由影响类型与入选标记推导
     */
    @Schema(description = "回归入选原因，由影响类型与入选标记推导",
            example = "自动入选：直接依赖变更文件，一跳波及")
    private String selectionReason;
}
