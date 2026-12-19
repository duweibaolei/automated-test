package com.dwl.service.test_management.application.vo.link;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 业务链路视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = BusinessLink.class, includeSuperclass = false,
        exclude = {"lastModifiedBy", "nodes"})
@Schema(description = "业务链路视图对象")
public class BusinessLinkVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链路 ID
     */
    @Schema(description = "链路 ID",
            example = "1")
    private Long id;

    /**
     * 状态：1-启用 0-禁用
     */
    @Schema(description = "状态：1-启用 0-禁用",
            example = "1")
    private Integer status;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 最后修改人
     */
    @Schema(description = "最后修改人",
            example = "1")
    private String updatedBy;

    /**
     * 关联用例数量
     */
    @Schema(description = "关联用例数量",
            example = "3")
    private Integer caseCount;

    /**
     * 链路节点列表 (按节点顺序升序)
     */
    @Schema(description = "链路节点列表 (按节点顺序升序)")
    private List<LinkNodeVO> nodes;
}
