package com.dwl.service.system.application.command.dict;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.DictType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 更新字典类型命令
 * <p>
 * 部分更新语义：字典类型编码/名称/状态/备注均可选，为空则不更新
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = DictType.class, includeSuperclass = true,
        exclude = {"description", "createdBy", "dictDataList",
                FIELD_ID, FIELD_CREATED_AT, FIELD_UPDATED_AT, FIELD_IS_DELETE})
@Schema(description = """
        更新字典类型命令
        
        部分更新语义：字典类型编码/名称/状态/备注均可选，为空则不更新
        """)
public class UpdateDictTypeCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字典类型 ID
     */
    @NotNull(message = "字典类型 ID 不能为空")
    @Schema(description = "字典类型 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long dictTypeId;

    /**
     * 备注 (为空则不更新)
     */
    @Schema(description = "备注 (为空则不更新)", example = "测试任务触发来源字典")
    private String remark;
}
