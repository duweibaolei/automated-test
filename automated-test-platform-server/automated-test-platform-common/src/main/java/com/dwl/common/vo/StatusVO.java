package com.dwl.common.vo;


import com.dwl.common.enums.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;

/**
 * 带启停状态的视图对象公共字段
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "带启停状态的视图对象公共字段")
public abstract class StatusVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 状态：1-启用、0-禁用
     */
    @Schema(description = "状态：1-启用、0-禁用",
            example = "1",
            implementation = EnableStatus.class)
    private Integer status;
}
