package com.dwl.mq.execution.consumer;

import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.execution.port.node.ExecNodeHeartbeatPort;
import com.dwl.mq.execution.message.ExecNodeHeartbeatMessage;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static com.dwl.common.constant.mq.MqConstant.EXECUTION_NODE_HEARTBEAT_QUEUE;
import static com.dwl.common.constant.mq.MqConstant.LISTENER_CONTAINER_FACTORY;

/**
 * 执行节点心跳消息监听器
 * <p>
 * 消费 `execution.node.heartbeat`，手动 ACK；反序列化失败或处理异常均拒绝且不重回队列，
 * 避免毒消息循环；心跳可高频重发，丢弃单条不影响节点最终在线状态
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class ExecNodeHeartbeatListener {

    /** 协作依赖：{@link ExecNodeHeartbeatPort} */
    private final ExecNodeHeartbeatPort execNodeHeartbeatPort;

    /**
     * 构造函数
     *
     * @param execNodeHeartbeatPort 心跳受理端口
     */
    public ExecNodeHeartbeatListener(ExecNodeHeartbeatPort execNodeHeartbeatPort) {
        this.execNodeHeartbeatPort = execNodeHeartbeatPort;
    }

    /**
     * 消费节点心跳消息
     *
     * @param message 原始消息
     * @param channel RabbitMQ 通道
     * @throws IOException 确认异常
     */
    @RabbitListener(queues = EXECUTION_NODE_HEARTBEAT_QUEUE,
            containerFactory = LISTENER_CONTAINER_FACTORY)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        ExecNodeHeartbeatMessage heartbeat;
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            heartbeat = JsonUtils.lenientMapper().readValue(body, ExecNodeHeartbeatMessage.class);
        } catch (Exception e) {
            log.error("节点心跳消息反序列化失败，消息将被丢弃", e);
            channel.basicNack(deliveryTag, false, false);
            return;
        }

        if (Objects.isNull(heartbeat.getNodeId()) || heartbeat.getNodeId().isBlank()) {
            log.warn("节点心跳缺少 nodeId, 消息将被丢弃：{}", heartbeat);
            channel.basicNack(deliveryTag, false, false);
            return;
        }

        try {
            execNodeHeartbeatPort.accept(heartbeat.toHeartbeatData());
        } catch (Exception e) {
            // 处理失败不重回队列：心跳周期性重发，单条失败不影响最终状态
            log.error("节点心跳处理失败，消息将被丢弃：nodeId={}", heartbeat.getNodeId(), e);
            channel.basicNack(deliveryTag, false, false);
            return;
        }
        channel.basicAck(deliveryTag, false);
    }
}
