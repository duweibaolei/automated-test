package com.dwl.mq.execution.consumer.result;

import com.dwl.mq.config.ExecutionResultRetryProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;

import static com.dwl.common.constant.mq.MqConstant.EXECUTION_RESULT_RETRY_COUNT_HEADER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 执行结果重试投递器测试
 * <p>
 * 覆盖 TD-192 的退避策略：10 秒、60 秒、300 秒三档，超出重试预算不再重投，
 * 关闭重试开关后同样直接进入死信
 *
 * @Author ByDWL
 */
class ExecutionResultRetryPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    private final ExecutionResultRetryProperties properties = new ExecutionResultRetryProperties();

    private final ExecutionResultRetryPublisher publisher =
            new ExecutionResultRetryPublisher(rabbitTemplate, properties);

    @Test
    @DisplayName("按 10 秒档位重投首次失败消息")
    void shouldRepublishToFirstDelayLevel() {
        boolean republished = publisher.republishForRetry(message(), 1);

        assertThat(republished).isTrue();
        verify(rabbitTemplate).send(eq(""),
                eq("atp.integration.execution.task.result.retry-delay.10"), any(Message.class));
    }

    @Test
    @DisplayName("按 60 秒与 300 秒档位逐级重投")
    void shouldRepublishToHigherDelayLevels() {
        publisher.republishForRetry(message(), 2);
        publisher.republishForRetry(message(), 3);

        verify(rabbitTemplate).send(eq(""),
                eq("atp.integration.execution.task.result.retry-delay.60"), any(Message.class));
        verify(rabbitTemplate).send(eq(""),
                eq("atp.integration.execution.task.result.retry-delay.300"), any(Message.class));
    }

    @Test
    @DisplayName("超出重试预算时不再重投")
    void shouldNotRepublishWhenBudgetExhausted() {
        boolean republished = publisher.republishForRetry(message(), 4);

        assertThat(republished).isFalse();
        verify(rabbitTemplate, never()).send(any(), any(), any(Message.class));
    }

    @Test
    @DisplayName("关闭重试开关后不再重投")
    void shouldNotRepublishWhenRetryDisabled() {
        properties.setRetryEnabled(false);

        boolean republished = publisher.republishForRetry(message(), 1);

        assertThat(republished).isFalse();
        verify(rabbitTemplate, never()).send(any(), any(), any(Message.class));
    }

    @Test
    @DisplayName("重投消息带递增的投递次数消息头")
    void shouldCarryRetryCountHeader() {
        publisher.republishForRetry(message(), 2);

        verify(rabbitTemplate).send(eq(""), eq("atp.integration.execution.task.result.retry-delay.60"),
                org.mockito.ArgumentMatchers.argThat(sent -> sent.getMessageProperties()
                        .getHeaders().get(EXECUTION_RESULT_RETRY_COUNT_HEADER).equals(2)));
    }

    @Test
    @DisplayName("重投发送失败时不冒泡异常并返回 false 转死信")
    void shouldReturnFalseWhenBrokerUnavailable() {
        doThrow(new AmqpException("Broker 不可用")).when(rabbitTemplate)
                .send(any(), any(), any(Message.class));

        boolean republished = publisher.republishForRetry(message(), 1);

        assertThat(republished).isFalse();
    }

    /**
     * 构造带消息 ID 的结果消息
     *
     * @return 消息
     */
    private Message message() {
        MessageProperties properties = new MessageProperties();
        properties.setMessageId("event-1");
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message("{\"executionId\":100}".getBytes(StandardCharsets.UTF_8), properties);
    }
}
