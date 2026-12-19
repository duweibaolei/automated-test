package com.dwl.service.agent.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.dao.agent.infrastructure.dto.AgentSessionSummaryRow;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * Agent 会话汇总视图对象
 * <p>
 * 按 sessionId 聚合后的会话摘要，不包含消息正文
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = AgentSessionSummaryRow.class, includeSuperclass = false)
@Schema(description = """
        Agent 会话汇总视图对象
        
        按 sessionId 聚合后的会话摘要，不包含消息正文
        """)
public class AgentConversationSessionVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;
}
