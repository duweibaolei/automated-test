package com.dwl.service.system.application.vo.envvariable;


import com.dwl.common.constant.system.MaskConstant;
import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 环境变量视图对象
 * <p>
 * 应用层出参，不暴露领域对象，敏感变量的值固定返回掩码，通过 hasValue 告知前端是否已有值，
 * 编辑时原样回传掩码表示不修改。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = EnvVariable.class, includeSuperclass = false)
@Schema(description = """
        环境变量视图对象
        
        应用层出参，不暴露领域对象，敏感变量的值固定返回掩码，通过 hasValue 告知前端是否已有值，
        编辑时原样回传掩码表示不修改。
        """)
public class EnvVariableVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否已有变量值
     */
    @Schema(description = "是否已有变量值",
            example = "true")
    private Boolean hasValue;

    /**
     * 环境变量实体转 VO
     *
     * @param env 环境变量实体
     * @return 环境变量 VO
     */
    public static EnvVariableVO from(EnvVariable env) {
        return BeanCopyUtils.copy(env, EnvVariableVO.class, (source, target) -> {
            boolean secret = Boolean.TRUE.equals(source.getIsSecret());
            target.set(EnvVariable::getVarValue,
                    secret ? MaskConstant.MASKED_VALUE : source.getVarValue());
            target.set(EnvVariable::getIsSecret, secret);
            target.setHasValue(StringUtils.isNotNull(source.getVarValue()));
        });
    }

}
