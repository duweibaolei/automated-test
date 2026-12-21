package com.dwl.model.domain.execution.port.node;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 执行节点心跳数据
 * <p>
 * MQ 心跳消息经端口传入应用层的最小上下文；只携带节点自身可上报的信息，
 * 不含数据库主键，节点名与执行器配置的 nodeId 一致
 *
 * @param nodeName      节点名 (执行器 nodeId)
 * @param event         事件名：registered
 * @param maxConcurrent 最大并发
 * @param browserType   浏览器类型
 * @param inFlight      正在执行的任务数
 * @param reportedAt    节点上报时间
 * @Author ByDWL
 */
@Schema(description = """
        执行节点心跳数据
        
        MQ 心跳消息经端口传入应用层的最小上下文；只携带节点自身可上报的信息，
        不含数据库主键，节点名与执行器配置的 nodeId 一致
        """)
public record ExecNodeHeartbeatData(
        @Schema(description = "节点名") String nodeName,
        @Schema(description = "事件名") String event,
        @Schema(description = "最大并发") Integer maxConcurrent,
        @Schema(description = "浏览器类型") String browserType,
        @Schema(description = "正在执行的任务数") Integer inFlight,
        @Schema(description = "节点上报时间") LocalDateTime reportedAt
) {
}