package com.dwl.service.execution.application.vo.scaling;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.execution.aggregate.ExecScalingConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.FIELD_ID;

/**
 * 执行节点弹性伸缩配置视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = ExecScalingConfig.class, includeSuperclass = false, exclude = FIELD_ID)
@Schema(description = "执行节点弹性伸缩配置视图对象")
public class ExecScalingConfigVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;
}
