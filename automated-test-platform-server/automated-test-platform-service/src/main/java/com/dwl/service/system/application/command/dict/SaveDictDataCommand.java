package com.dwl.service.system.application.command.dict;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.entity.DictData;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 保存字典数据命令
 * <p>
 * 字典类型 ID、标签和值必填，排序/状态/备注可选
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = DictData.class,
        exclude = {"dictType", "sortOrder", "cssClass", "description", "createdBy",
                FIELD_ID, FIELD_CREATED_AT, FIELD_UPDATED_AT, FIELD_IS_DELETE})
@Schema(description = """
        保存字典数据命令
        
        字典类型 ID、标签和值必填，排序/状态/备注可选
        """)
public class SaveDictDataCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字典类型 ID
     */
    @NotNull(message = "字典类型 ID 不能为空")
    @Schema(description = "字典类型 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long dictTypeId;

    /**
     * 排序 (升序)
     */
    @Schema(description = "排序 (升序)",
            example = "1")
    private Integer sort;

    /**
     * 备注
     */
    @Schema(description = "备注",
            example = "手动触发测试任务")
    private String remark;
}
