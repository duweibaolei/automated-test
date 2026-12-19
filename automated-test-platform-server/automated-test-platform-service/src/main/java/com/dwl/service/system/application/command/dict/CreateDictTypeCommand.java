package com.dwl.service.system.application.command.dict;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.DictType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 创建字典类型命令
 * <p>
 * 字典类型编码和名称必填，状态和备注可选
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
        创建字典类型命令
        
        字典类型编码和名称必填，状态和备注可选
        """)
public class CreateDictTypeCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 备注
     */
    @Schema(description = "备注", example = "测试任务触发来源字典")
    private String remark;
}
