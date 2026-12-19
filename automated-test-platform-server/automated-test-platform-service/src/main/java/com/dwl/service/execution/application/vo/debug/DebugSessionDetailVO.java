package com.dwl.service.execution.application.vo.debug;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.execution.aggregate.DebugSession;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 单步调试会话详情视图对象
 * <p>
 * 包含会话全部字段，截图按 Base64 原样返回，由前端直接渲染
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = DebugSession.class, includeSuperclass = false)
@Schema(description = """
        单步调试会话详情视图对象
        
        包含会话全部字段，截图按 Base64 原样返回，由前端直接渲染
        """)
public class DebugSessionDetailVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;
}
