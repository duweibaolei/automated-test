package com.dwl.common.vo;


import com.dwl.common.dynamic.DynamicFieldSupport;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 视图对象公共字段（主键与审计时间）
 *
 * @Author ByDWL
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "视图对象公共字段（主键与审计时间）")
public abstract class BaseVO extends DynamicFieldSupport implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID
     */
    @Schema(description = "主键 ID")
    private Long id;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
