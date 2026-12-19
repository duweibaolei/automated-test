package com.dwl.service.quality.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 缺陷记录视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = DefectRecord.class, includeSuperclass = false)
@Schema(description = "缺陷记录视图对象")
public class DefectVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 缺陷 ID
     */
    @Schema(description = "缺陷 ID")
    private Long id;

    /**
     * 关联用例编号
     */
    @Schema(description = "关联用例编号")
    private String caseNo;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
