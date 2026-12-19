package com.dwl.service.test_management.application.vo.tag;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 用例标签视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = CaseTag.class, includeSuperclass = false)
@Schema(description = "用例标签视图对象")
public class CaseTagVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绑定用例数量
     */
    @Schema(description = "绑定用例数量",
            example = "5")
    private Integer boundCaseCount;
}
