package com.dwl.service.test_management.application.vo.link;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.test_management.entity.LinkNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 链路节点视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = LinkNode.class, includeSuperclass = false)
@Schema(description = "链路节点视图对象")
public class LinkNodeVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点 ID
     */
    @Schema(description = "节点 ID",
            example = "1")
    private Long id;
}
