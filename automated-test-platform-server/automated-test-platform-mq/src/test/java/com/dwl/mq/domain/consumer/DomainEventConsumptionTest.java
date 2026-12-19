package com.dwl.mq.domain.consumer;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.common.enums.SourceType;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.mq.config.RabbitMqConfig;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_ID;
import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_TYPE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatObject;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 领域事件消费点对点测试
 * <p>
 * 不依赖 RabbitMQ Broker，按「发布端转换器序列化 + 消费者类型还原 + 分发器路由」完整走一遍：
 * 消息体与事件头由生产端写入，消费端先按类型头还原，再由分发器路由到已注册处理器并确认。
 *
 * @Author ByDWL
 */
class DomainEventConsumptionTest {

    /**
     * 与发布端、消费端共用同一个转换器配置
     */
    private final MessageConverter converter = new RabbitMqConfig().jacksonMessageConverter();

    /**
     * 变更分析完成事件应可被消费并路由到处理器
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldConsumeChangeAnalysisCompletedEvent() throws IOException {
        ChangeAnalysisCompletedEvent event = new ChangeAnalysisCompletedEvent(ChangeAnalysis.create(
                "AN-20261217-0001", 1L, "master", "a1b2c3", "d4e5f6",
                SourceType.AUTO.getCode(), null));
        Message message = converter.toMessage(event, eventProperties(event));

        // 监听容器的第一步：按类型头还原消息体，受信包缺失时在此抛异常且消息反复重投
        assertThatObject(converter.fromMessage(message)).isInstanceOf(ChangeAnalysisCompletedEvent.class);

        List<DomainEvent> received = new ArrayList<>();
        DomainEventDispatcher dispatcher = new DomainEventDispatcher(List.of(recordingHandler(received)));
        Channel channel = mock(Channel.class);

        dispatcher.onMessage(message, channel);

        assertThat(received).hasSize(1);
        ChangeAnalysisCompletedEvent actual = (ChangeAnalysisCompletedEvent) received.getFirst();
        assertThat(actual.getAnalysisId()).isEqualTo(event.getAnalysisId());
        assertThat(actual.getAnalysisNo()).isEqualTo("AN-20261217-0001");
        assertThat(actual.getEventId()).isEqualTo(event.getEventId());
        verify(channel).basicAck(anyLong(), eq(false));
    }

    /**
     * 无对应处理器的事件表示平台不关心，应确认忽略而不是转入死信
     * <p>
     * 重复投递同一类型仍应确认，且不产生死信，避免死信队列堆积无用消息
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldAckAndIgnoreWhenNoHandlerRegistered() throws IOException {
        MessageProperties properties = new MessageProperties();
        properties.setHeader(HEADER_EVENT_TYPE, "UserLoginEvent");
        properties.setHeader(HEADER_EVENT_ID, "evt-login-1");
        properties.setDeliveryTag(8L);
        Message message = new Message("{\"userId\":1}".getBytes(StandardCharsets.UTF_8), properties);

        DomainEventDispatcher dispatcher = new DomainEventDispatcher(List.of());
        Channel channel = mock(Channel.class);

        dispatcher.onMessage(message, channel);
        dispatcher.onMessage(message, channel);

        verify(channel, times(2)).basicAck(8L, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
    }

    /**
     * 组装生产端写入的事件头
     *
     * @param event 领域事件
     * @return 消息属性
     */
    private MessageProperties eventProperties(DomainEvent event) {
        MessageProperties properties = new MessageProperties();
        properties.setHeader(HEADER_EVENT_TYPE, event.getEventType());
        properties.setHeader(HEADER_EVENT_ID, event.getEventId());
        return properties;
    }

    /**
     * 构造记录已处理事件的测试处理器
     *
     * @param received 已处理事件收集列表
     * @return 事件处理器
     */
    private DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> recordingHandler(
            List<DomainEvent> received) {
        return new DomainEventDispatcher.DomainEventHandler<>() {
            @Override
            public void handle(ChangeAnalysisCompletedEvent event) {
                received.add(event);
            }

            @Override
            public Class<ChangeAnalysisCompletedEvent> eventType() {
                return ChangeAnalysisCompletedEvent.class;
            }
        };
    }
}
