package com.dwl.service.agent.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * Agent 会话分页查询
 * <p>
 * 会话列表按 sessionId 聚合，一个会话下可挂多次编排运行
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = """
        Agent 会话分页查询
        
        会话列表按 sessionId 聚合，一个会话下可挂多次编排运行
        """)
public class AgentConversationPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 会话 ID 关键字
     */
    @Schema(description = "会话 ID 关键字",
            example = "CA-20260704")
    private String keyword;
}
