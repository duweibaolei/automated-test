package com.dwl.service.system.application.command.dict;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除字典数据命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除字典数据命令")
public class DeleteDictDataCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字典类型 ID
     */
    @NotNull(message = "字典类型 ID 不能为空")
    @Schema(description = "字典类型 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long dictTypeId;

    /**
     * 字典数据 ID
     */
    @NotNull(message = "字典数据 ID 不能为空")
    @Schema(description = "字典数据 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long dictDataId;
}
