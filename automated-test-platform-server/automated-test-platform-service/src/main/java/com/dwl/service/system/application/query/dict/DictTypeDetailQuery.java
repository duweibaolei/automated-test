package com.dwl.service.system.application.query.dict;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 字典类型详情查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "字典类型详情查询")
public class DictTypeDetailQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字典类型 ID
     */
    @NotNull(message = "字典类型 ID 不能为空")
    @Schema(description = "字典类型 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long dictTypeId;
}
