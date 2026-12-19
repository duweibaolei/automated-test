package com.dwl.mq.execution.message;

import com.dwl.model.domain.execution.port.node.ExecNodeHeartbeatData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * 执行节点心跳消息
 * <p>
 * 对应执行器 `execution.node.heartbeat` 的负载：event/nodeId/concurrency/schemaVersion/
 * browserType/timestamp 与运行态快照 inFlight；未知字段忽略，兼容节点后续扩展
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = """
        执行节点心跳消息
        
        对应执行器 `execution.node.heartbeat` 的负载：event/nodeId/concurrency/schemaVersion/
        browserType/timestamp 与运行态快照 inFlight；未知字段忽略，兼容节点后续扩展
        """)
public class ExecNodeHeartbeatMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 事件名：registered
     */
    @Schema(description = "事件名：registered")
    private String event;

    /**
     * 节点 ID（执行器主机名或显式配置）
     */
    @Schema(description = "节点 ID（执行器主机名或显式配置）")
    private String nodeId;

    /**
     * 最大并发
     */
    @Schema(description = "最大并发")
    private Integer concurrency;

    /**
     * 节点支持的最大指令版本
     */
    @Schema(description = "节点支持的最大指令版本")
    private Integer schemaVersion;

    /**
     * 浏览器类型
     */
    @Schema(description = "浏览器类型")
    private String browserType;

    /**
     * 节点上报时间（ISO-8601）
     */
    @Schema(description = "节点上报时间（ISO-8601）")
    private String timestamp;

    /**
     * 正在执行的任务数
     */
    @Schema(description = "正在执行的任务数")
    private Integer inFlight;

    /**
     * 解析节点上报时间，无法解析时退回本机时间
     *
     * @param raw 原始时间字符串
     * @return 本地时间
     */
    private static LocalDateTime parseTimestamp(String raw) {
        if (Objects.isNull(raw) || raw.isBlank()) {
            return LocalDateTime.now();
        }
        try {
            return OffsetDateTime.parse(raw)
                    .atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime();
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDateTime.parse(raw);
            } catch (DateTimeParseException alsoIgnored) {
                return LocalDateTime.now();
            }
        }
    }

    /**
     * 转换为端口数据
     *
     * @return 心跳端口数据
     */
    public ExecNodeHeartbeatData toHeartbeatData() {
        return new ExecNodeHeartbeatData(nodeId, event, concurrency, browserType, inFlight,
                parseTimestamp(timestamp));
    }

    /**
     * 日志输出不包含运行态细节之外的敏感内容
     *
     * @return 字符串表示
     */
    @Override
    public String toString() {
        return "ExecNodeHeartbeatMessage(event=" + event + ", nodeId=" + nodeId
                + ", concurrency=" + concurrency + ", browserType=" + browserType
                + ", inFlight=" + inFlight + ", timestamp=" + timestamp + ")";
    }
}
