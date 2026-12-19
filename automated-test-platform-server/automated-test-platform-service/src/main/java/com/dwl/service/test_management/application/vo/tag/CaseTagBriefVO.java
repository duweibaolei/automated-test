package com.dwl.service.test_management.application.vo.tag;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 用例已绑定标签视图对象
 * <p>
 * 只保留展示所需的标识、名称与颜色，不重复携带绑定计数
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = CaseTag.class, includeSuperclass = false)
@Schema(description = """
        用例已绑定标签视图对象
        
        只保留展示所需的标识、名称与颜色，不重复携带绑定计数
        """)
public class CaseTagBriefVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标签 ID
     */
    @Schema(description = "标签 ID",
            example = "1")
    private Long id;
}
