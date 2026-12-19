package com.dwl.service.system.application.vo.environment;


import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.aggregate.Environment;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 环境视图对象
 * <p>
 * 应用层出参，不暴露领域对象，包含环境配置的基本信息。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = Environment.class, includeSuperclass = false)
@Schema(description = """
        环境视图对象
        
        应用层出参，不暴露领域对象，包含环境配置的基本信息。
        """)
public class EnvironmentVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境视图实体转 VO
     *
     * @param env 环境视图实体
     * @return 环境视图 VO
     */
    public static EnvironmentVO from(Environment env) {
        return BeanCopyUtils.copy(env, EnvironmentVO.class);
    }
}
