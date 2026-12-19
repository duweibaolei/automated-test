package com.dwl.dao.agent.infrastructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Agent 会话汇总行
 * <p>
 * 基础设施层的聚合查询结果对象，承载按 sessionId 分组后的会话汇总数据，
 * 仅用于读侧查询，不参与写入。
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        Agent 会话汇总行
        
        基础设施层的聚合查询结果对象，承载按 sessionId 分组后的会话汇总数据，
        仅用于读侧查询，不参与写入。
        """)
public class AgentSessionSummaryRow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 会话 ID
     */
    @Schema(description = "会话 ID")
    private String sessionId;

    /**
     * 该会话下的编排运行次数
     */
    @Schema(description = "该会话下的编排运行次数")
    private Long runCount;

    /**
     * 该会话下的消息条数
     */
    @Schema(description = "该会话下的消息条数")
    private Long messageCount;

    /**
     * 最近一次消息时间
     */
    @Schema(description = "最近一次消息时间")
    private LocalDateTime lastActiveAt;
}
