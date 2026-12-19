package com.dwl.mq.domain.consumer;

import com.dwl.mq.config.DomainEventPublishProperties;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static com.dwl.common.constant.common.DomainEventConstant.*;
import static com.dwl.common.constant.mq.MqConstant.*;

/**
 * 领域事件死信受控重投监听器
 * <p>
 * 消费领域事件死信队列并把事件重投回领域事件主交换机，使「可重放」不再只停留在
 * 「消息停在死信队列等人工 shovel」；重投次数由消息头累加，达到上限后放弃并记录错误日志，
 * 避免死信与主队列之间无限往返。
 * <p>
 * 重投安全性依赖分发器的处理器级去重键：已成功执行的处理器在重放时被跳过，只有失败的处理器会再次执行。
 * 缺少事件类型头的消息无法确定路由键，直接确认归档；重投发送异常时消息留在死信队列等待下一轮，
 * 重投次数到那时才累加，不会因中间件短暂不可用耗尽重投预算
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "atp.mq.domain-event.dead-letter", name = "replay-enabled",
        havingValue = "true", matchIfMissing = true)
public class DomainEventDeadLetterReplayListener {

    /**
     * 领域事件操作模板，用于把死信重投回主交换机
     */
    private final RabbitTemplate rabbitTemplate;

    /**
     * 领域事件发布配置，提供死信重投上限
     */
    private final DomainEventPublishProperties properties;

    /**
     * 消费领域事件死信并按上限受控重投
     *
     * @param message 死信消息
     * @param channel RabbitMQ 通道
     * @throws IOException 确认异常
     */
    @RabbitListener(queues = DOMAIN_EVENT_DEAD_LETTER_QUEUE, containerFactory = LISTENER_CONTAINER_FACTORY)
    public void onDeadLetter(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String eventType = header(message, HEADER_EVENT_TYPE);
        String eventId = header(message, HEADER_EVENT_ID);
        int replayCount = replayCount(message);
        if (Objects.isNull(eventType) || eventType.isBlank()) {
            // 缺事件类型无法拼路由键，重投必然再次失败；确认归档，避免无效消息长期占用死信队列
            log.error("领域事件死信缺少事件类型，放弃重投并归档，eventId={}, replayCount={}, body={}",
                    eventId, replayCount, bodyPreview(message));
            channel.basicAck(deliveryTag, false);
            return;
        }
        int maxReplay = properties.getDeadLetter().getMaxReplay();
        if (replayCount >= maxReplay) {
            log.error("领域事件死信达到最大重投次数，放弃重投并归档，eventType={}, eventId={}, replayCount={}, maxReplay={}, body={}",
                    eventType, eventId, replayCount, maxReplay, bodyPreview(message));
            channel.basicAck(deliveryTag, false);
            return;
        }
        try {
            Message replay = new Message(message.getBody(), message.getMessageProperties());
            replay.getMessageProperties().setHeader(HEADER_REPLAY_COUNT, replayCount + 1);
            rabbitTemplate.send(DOMAIN_EVENT_EXCHANGE, DOMAIN_EVENT_ROUTING_KEY_PREFIX + eventType, replay);
            log.warn("领域事件死信已重投，eventType={}, eventId={}, replayCount={}, maxReplay={}",
                    eventType, eventId, replayCount + 1, maxReplay);
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            // 重投发送失败多为中间件不可用：消息重回死信队列等下一轮，重投次数未累加，
            // 不会因为短期故障提前耗尽重投预算
            log.error("领域事件死信重投失败，保留在死信队列等待下一轮，eventType={}, eventId={}, replayCount={}, reason={}",
                    eventType, eventId, replayCount, e.getMessage(), e);
            channel.basicNack(deliveryTag, false, true);
        }
    }

    /**
     * 读取字符串类型的消息头
     *
     * @param message 消息
     * @param name    头名称
     * @return 头值；缺失返回 null
     */
    private String header(Message message, String name) {
        Object value = message.getMessageProperties().getHeader(name);
        return Objects.isNull(value) ? null : value.toString();
    }

    /**
     * 读取已重投次数
     *
     * @param message 消息
     * @return 重投次数；缺失或非法返回 0
     */
    private int replayCount(Message message) {
        String raw = header(message, HEADER_REPLAY_COUNT);
        if (Objects.isNull(raw) || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            log.warn("领域事件死信重投次数非法，按 0 处理，replayCount={}", raw);
            return 0;
        }
    }

    /**
     * 截取消息体前缀用于错误归档
     *
     * @param message 消息
     * @return 消息体前缀
     */
    private String bodyPreview(Message message) {
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        return body.length() > 512 ? body.substring(0, 512) : body;
    }
}
