package com.dwl.model.domain.execution.port.execution;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行过程日志条目
 * <p>
 * 由执行节点产生、经消息队列写入 Redis 的实时日志；seq 在同一执行记录内单调递增，
 * time 使用本地时间文本以跨语言透传
 *
 * @param executionId 执行记录 ID
 * @param seq         单调递增序号
 * @param time        日志时间
 * @param level       日志级别
 * @param message     日志正文
 * @param stepOrder   关联步骤序号
 * @param caseNo      用例编号
 * @Author ByDWL
 */
@Schema(description = """
        执行过程日志条目
        
        由执行节点产生、经消息队列写入 Redis 的实时日志；seq 在同一执行记录内单调递增，
        time 使用本地时间文本以跨语言透传
        """)
public record ExecutionLogEntry(
        @Schema(description = "执行记录 ID") Long executionId,
        @Schema(description = "单调递增序号") Long seq,
        @Schema(description = "日志时间") String time,
        @Schema(description = "日志级别") String level,
        @Schema(description = "日志正文") String message,
        @Schema(description = "关联步骤序号") Integer stepOrder,
        @Schema(description = "用例编号") String caseNo
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
