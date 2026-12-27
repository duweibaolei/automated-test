package com.dwl.mq.execution.consumer;

import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.execution.port.execution.log.ExecutionLogStore;
import com.dwl.mq.execution.message.ExecutionLogMessage;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static com.dwl.common.constant.mq.MqConstant.EXECUTION_LOG_QUEUE;
import static com.dwl.common.constant.mq.MqConstant.LISTENER_CONTAINER_FACTORY;

/**
 * 执行过程日志监听器
 * <p>
 * 消费执行节点上报的实时日志并写入日志存储；手动 ACK，反序列化失败或写入异常均拒绝消息
 * 且不重回队列，避免毒消息循环
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class ExecutionLogListener {

    /** 协作依赖：{@link ExecutionLogStore} */
    private final ExecutionLogStore executionLogStore;

    /**
     * 构造函数
     *
     * @param executionLogStore 执行日志存储
     */
    public ExecutionLogListener(ExecutionLogStore executionLogStore) {
        this.executionLogStore = executionLogStore;
    }

    /**
     * 消费执行日志消息
     *
     * @param message 原始消息
     * @param channel RabbitMQ 通道
     * @throws IOException 确认异常
     */
    @RabbitListener(queues = EXECUTION_LOG_QUEUE,
            containerFactory = LISTENER_CONTAINER_FACTORY)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        ExecutionLogMessage logMessage;
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            logMessage = JsonUtils.lenientMapper().readValue(body, ExecutionLogMessage.class);
        } catch (Exception e) {
            log.error("执行日志消息反序列化失败，消息将被丢弃", e);
            channel.basicNack(deliveryTag, false, false);
            return;
        }

        try {
            executionLogStore.append(logMessage.toEntry());
        } catch (Exception e) {
            // 日志写入失败不重回队列：日志仅用于实时观察，避免毒消息循环
            log.warn("执行日志写入失败，消息将被丢弃：executionId={}", logMessage.getExecutionId(), e);
            channel.basicNack(deliveryTag, false, false);
            return;
        }
        channel.basicAck(deliveryTag, false);
    }
}
