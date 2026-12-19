package com.dwl.service.agent.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.agent.entity.AgentToolCall;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * Agent 工具调用视图对象
 * <p>
 * 落库后的工具调用留痕，按编排运行 ID 查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = AgentToolCall.class, includeSuperclass = false)
@Schema(description = """
        Agent 工具调用视图对象
        
        落库后的工具调用留痕，按编排运行 ID 查询
        """)
public class AgentToolCallVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 工具调用 ID
     */
    @Schema(description = "工具调用 ID")
    private Long id;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
