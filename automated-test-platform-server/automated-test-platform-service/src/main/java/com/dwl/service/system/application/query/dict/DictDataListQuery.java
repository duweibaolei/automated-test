package com.dwl.service.system.application.query.dict;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 字典数据列表查询
 * <p>
 * 按字典类型编码查询该类型下的数据项
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        字典数据列表查询
        
        按字典类型编码查询该类型下的数据项
        """)
public class DictDataListQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字典类型编码
     */
    @NotBlank(message = "字典类型编码不能为空")
    @Schema(description = "字典类型编码", example = "trigger_source", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dictType;
}
