package com.dwl.service.agent.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.agent.aggregate.AgentConversation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * Agent 会话消息视图对象
 * <p>
 * 会话下的单条消息，携带所属编排运行 ID 以便前端按 run 归组
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = AgentConversation.class, includeSuperclass = false,
        exclude = {"tokenUsage", "toolCalls"})
@Schema(description = """
        Agent 会话消息视图对象
        
        会话下的单条消息，携带所属编排运行 ID 以便前端按 run 归组
        """)
public class AgentConversationMessageVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 对话 ID
     */
    @Schema(description = "对话 ID")
    private Long id;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
