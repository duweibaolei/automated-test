package com.dwl.service.execution.application.vo.node;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.execution.aggregate.ExecNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 执行节点视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = ExecNode.class, includeSuperclass = false)
@Schema(description = "执行节点视图对象")
public class ExecNodeVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;
}
