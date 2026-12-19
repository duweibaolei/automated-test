package com.dwl.mq.domain.consumer;

import com.dwl.mq.config.DomainEventPublishProperties;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static com.dwl.common.constant.common.DomainEventConstant.*;
import static com.dwl.common.constant.mq.MqConstant.DOMAIN_EVENT_EXCHANGE;
import static com.dwl.common.constant.mq.MqConstant.DOMAIN_EVENT_ROUTING_KEY_PREFIX;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 领域事件死信受控重投测试
 * <p>
 * 覆盖未达上限重投、达到上限放弃、缺事件类型放弃与重投发送失败保留四类分支，
 * 不依赖真实 RabbitMQ Broker
 *
 * @Author ByDWL
 */
class DomainEventDeadLetterReplayListenerTest {

    /**
     * 死信重投上限，构造重投预算边界
     */
    private static final int MAX_REPLAY = 2;

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    private final DomainEventPublishProperties properties = new DomainEventPublishProperties();

    private final Channel channel = mock(Channel.class);

    /**
     * 未达重投上限时应重投回主交换机并累加重投次数
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldReplayDeadLetterAndAck() throws IOException {
        properties.getDeadLetter().setMaxReplay(MAX_REPLAY);
        DomainEventDeadLetterReplayListener listener = listener();

        listener.onDeadLetter(message("UserStatusChangedEvent", "evt-9", 1L, 0), channel);

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(DOMAIN_EVENT_EXCHANGE),
                eq(DOMAIN_EVENT_ROUTING_KEY_PREFIX + "UserStatusChangedEvent"), captor.capture());
        Object replayHeader = captor.getValue().getMessageProperties().getHeader(HEADER_REPLAY_COUNT);
        assertThat(replayHeader).isEqualTo(1);
        verify(channel).basicAck(1L, false);
    }

    /**
     * 达到重投上限时应放弃重投并确认归档，不产生死信往返
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldGiveUpWhenReplayLimitReached() throws IOException {
        properties.getDeadLetter().setMaxReplay(MAX_REPLAY);
        DomainEventDeadLetterReplayListener listener = listener();

        listener.onDeadLetter(message("UserLoginEvent", "evt-10", 2L, MAX_REPLAY), channel);

        verify(rabbitTemplate, never()).send(anyString(), anyString(), any(Message.class));
        verify(channel).basicAck(2L, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
    }

    /**
     * 缺少事件类型头时无法拼装路由键，应确认归档而不重投
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldGiveUpWhenEventTypeMissing() throws IOException {
        DomainEventDeadLetterReplayListener listener = listener();
        MessageProperties messageProperties = new MessageProperties();
        messageProperties.setHeader(HEADER_EVENT_ID, "evt-11");
        messageProperties.setDeliveryTag(3L);
        Message message = new Message("{\"id\":1}".getBytes(StandardCharsets.UTF_8), messageProperties);

        listener.onDeadLetter(message, channel);

        verify(rabbitTemplate, never()).send(anyString(), anyString(), any(Message.class));
        verify(channel).basicAck(3L, false);
    }

    /**
     * 重投发送失败时应重回死信队列等待下一轮，且不消耗重投次数
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldKeepInDeadLetterWhenReplayFails() throws IOException {
        DomainEventDeadLetterReplayListener listener = listener();
        doThrow(new AmqpException("Broker 不可用"))
                .when(rabbitTemplate).send(anyString(), anyString(), any(Message.class));

        listener.onDeadLetter(message("UserDeletedEvent", "evt-12", 4L, 0), channel);

        verify(channel).basicNack(4L, false, true);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    /**
     * 重投次数为 0 时也应正常重投，保证首次死信即可回收
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldReplayAtFirstDeadLetter() throws IOException {
        DomainEventDeadLetterReplayListener listener = listener();

        listener.onDeadLetter(message("ChangeAnalysisCompletedEvent", "evt-13", 5L, 0), channel);

        verify(rabbitTemplate).send(eq(DOMAIN_EVENT_EXCHANGE),
                eq(DOMAIN_EVENT_ROUTING_KEY_PREFIX + "ChangeAnalysisCompletedEvent"), any(Message.class));
        verify(channel).basicAck(5L, false);
    }

    /**
     * 构造被测监听器
     *
     * @return 死信重投监听器
     */
    private DomainEventDeadLetterReplayListener listener() {
        return new DomainEventDeadLetterReplayListener(rabbitTemplate, properties);
    }

    /**
     * 构造死信消息
     *
     * @param eventType   事件类型
     * @param eventId     事件唯一标识
     * @param deliveryTag 投递标签
     * @param replayCount 已重投次数
     * @return 死信消息
     */
    private Message message(String eventType, String eventId, long deliveryTag, int replayCount) {
        MessageProperties messageProperties = new MessageProperties();
        messageProperties.setHeader(HEADER_EVENT_TYPE, eventType);
        messageProperties.setHeader(HEADER_EVENT_ID, eventId);
        messageProperties.setHeader(HEADER_REPLAY_COUNT, replayCount);
        messageProperties.setDeliveryTag(deliveryTag);
        return new Message("{\"id\":1}".getBytes(StandardCharsets.UTF_8), messageProperties);
    }
}
