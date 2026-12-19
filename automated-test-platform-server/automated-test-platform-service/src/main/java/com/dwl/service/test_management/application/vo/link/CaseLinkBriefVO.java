package com.dwl.service.test_management.application.vo.link;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 用例已绑定链路视图对象
 * <p>
 * 只保留展示所需的标识、编号与名称，不携带节点与关联计数
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = BusinessLink.class, includeSuperclass = false,
        exclude = {"description", "source", "status", "version", "createdBy", "lastModifiedBy", "nodes"})
@Schema(description = """
        用例已绑定链路视图对象
        
        只保留展示所需的标识、编号与名称，不携带节点与关联计数
        """)
public class CaseLinkBriefVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路 ID
     */
    @Schema(description = "链路 ID",
            example = "1")
    private Long id;
}
