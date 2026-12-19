package com.dwl.mq.domain.consumer;

import com.dwl.common.enums.SourceType;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.mq.config.RabbitMqConfig;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_ID;
import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_TYPE;
import static com.dwl.common.constant.system.RedisKey.DOMAIN_EVENT_DEDUP_KEY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 领域事件部分失败重放测试
 * <p>
 * 覆盖「一个处理器成功、一个失败」时消息转死信并释放事件去重键；
 * 重放同一 eventId 时只执行失败处理器，已成功处理器按处理器级去重键跳过
 *
 * @Author ByDWL
 */
class DomainEventDispatcherPartialFailureTest {

    private static final String HANDLER_SEPARATOR = ":handler:";

    private final MessageConverter converter = new RabbitMqConfig().jacksonMessageConverter();

    private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOperations = mock(ValueOperations.class);

    /**
     * 部分失败时应拒绝到死信并释放事件去重键，重放只执行失败处理器
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldReleaseDedupAndReplayOnlyFailedHandler() throws IOException {
        ChangeAnalysisCompletedEvent event = new ChangeAnalysisCompletedEvent(ChangeAnalysis.create(
                "AN-20261217-0001", 1L, "master", "a1b2c3", "d4e5f6",
                SourceType.AUTO.getCode(), null));
        String eventKey = DOMAIN_EVENT_DEDUP_KEY + event.getEventId();
        String successKey = eventKey + HANDLER_SEPARATOR + SuccessHandler.class.getName();
        String flakyKey = eventKey + HANDLER_SEPARATOR + FlakyHandler.class.getName();

        List<String> handled = new ArrayList<>();
        SuccessHandler successHandler = new SuccessHandler(handled);
        FlakyHandler flakyHandler = new FlakyHandler(handled);
        DomainEventDispatcher dispatcher = new DomainEventDispatcher(
                List.of(successHandler, flakyHandler), redisTemplate);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(eq(eventKey), eq("1"), any(Duration.class))).thenReturn(true);
        when(redisTemplate.hasKey(successKey)).thenReturn(false, true);
        when(redisTemplate.hasKey(flakyKey)).thenReturn(false);

        Channel channel = mock(Channel.class);
        dispatcher.onMessage(message(event, 1L), channel);

        verify(channel).basicNack(1L, false, false);
        verify(channel, never()).basicAck(1L, false);
        verify(redisTemplate).delete(eventKey);
        verify(valueOperations).set(eq(successKey), eq("1"), any(Duration.class));
        assertThat(handled).containsExactly("success", "flaky");

        dispatcher.onMessage(message(event, 2L), channel);

        verify(channel).basicAck(2L, false);
        verify(valueOperations).set(eq(flakyKey), eq("1"), any(Duration.class));
        assertThat(successHandler.invocationCount).isEqualTo(1);
        assertThat(flakyHandler.invocationCount).isEqualTo(2);
        assertThat(handled).containsExactly("success", "flaky", "flaky");
    }

    /**
     * 全部处理器成功时确认消息并登记处理器级去重键
     *
     * @throws IOException 确认异常
     */
    @Test
    void shouldAckWhenAllHandlersSucceed() throws IOException {
        ChangeAnalysisCompletedEvent event = new ChangeAnalysisCompletedEvent(ChangeAnalysis.create(
                "AN-20261217-0002", 1L, "master", "a1b2c3", "d4e5f6",
                SourceType.AUTO.getCode(), null));
        String eventKey = DOMAIN_EVENT_DEDUP_KEY + event.getEventId();

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(eq(eventKey), eq("1"), any(Duration.class))).thenReturn(true);
        when(redisTemplate.hasKey(anyString())).thenReturn(false);

        DomainEventDispatcher dispatcher = new DomainEventDispatcher(
                List.of(new SuccessHandler(new ArrayList<>())), redisTemplate);
        Channel channel = mock(Channel.class);

        dispatcher.onMessage(message(event, 3L), channel);

        verify(channel).basicAck(3L, false);
        verify(channel, never()).basicNack(anyLong(), eq(false), eq(false));
    }

    /**
     * 组装发布端格式的领域事件消息
     *
     * @param event       领域事件
     * @param deliveryTag 投递标签
     * @return 消息
     */
    private Message message(ChangeAnalysisCompletedEvent event, long deliveryTag) {
        MessageProperties properties = new MessageProperties();
        properties.setHeader(HEADER_EVENT_TYPE, event.getEventType());
        properties.setHeader(HEADER_EVENT_ID, event.getEventId());
        Message message = converter.toMessage(event, properties);
        message.getMessageProperties().setDeliveryTag(deliveryTag);
        return message;
    }

    /**
     * 正常处理器
     */
    private static class SuccessHandler implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

        private final List<String> handled;
        private int invocationCount;

        /**
         * 构造函数
         *
         * @param handled 已处理标记列表
         */
        SuccessHandler(List<String> handled) {
            this.handled = handled;
        }

        /**
         * 记录处理成功
         *
         * @param event 领域事件
         */
        @Override
        public void handle(ChangeAnalysisCompletedEvent event) {
            invocationCount++;
            handled.add("success");
        }

        /**
         * 声明事件类型
         *
         * @return 事件类型
         */
        @Override
        public Class<ChangeAnalysisCompletedEvent> eventType() {
            return ChangeAnalysisCompletedEvent.class;
        }
    }

    /**
     * 首次执行失败的处理器，用于验证重放
     */
    private static class FlakyHandler implements DomainEventDispatcher.DomainEventHandler<ChangeAnalysisCompletedEvent> {

        private final List<String> handled;
        private int invocationCount;
        private boolean failOnce = true;

        /**
         * 构造函数
         *
         * @param handled 已处理标记列表
         */
        FlakyHandler(List<String> handled) {
            this.handled = handled;
        }

        /**
         * 首次执行抛错，之后成功
         *
         * @param event 领域事件
         */
        @Override
        public void handle(ChangeAnalysisCompletedEvent event) {
            invocationCount++;
            handled.add("flaky");
            if (failOnce) {
                failOnce = false;
                throw new IllegalStateException("报告生成临时失败");
            }
        }

        /**
         * 声明事件类型
         *
         * @return 事件类型
         */
        @Override
        public Class<ChangeAnalysisCompletedEvent> eventType() {
            return ChangeAnalysisCompletedEvent.class;
        }
    }
}
