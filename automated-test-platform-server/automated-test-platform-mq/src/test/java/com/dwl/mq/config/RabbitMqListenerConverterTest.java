package com.dwl.mq.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 监听容器消息转换器测试
 * <p>
 * 验证监听侧不预解析 JSON：非法 JSON 报文也应原样交给监听器处理，
 * 由监听器统一记录毒消息失败并进入死信，而不是在容器转换阶段绕过失败记录。
 *
 * @Author ByDWL
 */
class RabbitMqListenerConverterTest {

    /**
     * 监听容器工厂应使用简单字节转换器，非法 JSON 不预解析报错
     */
    @Test
    @DisplayName("监听容器使用字节转换器且非法 JSON 不抛转换异常")
    void shouldUseRawConverterAndPassThroughPoisonJson() {
        RabbitMqConfig config = new RabbitMqConfig();
        SimpleRabbitListenerContainerFactory factory =
                config.mq_ListenerContainerFactory(mock(ConnectionFactory.class));
        MessageConverter converter = (MessageConverter) ReflectionTestUtils.getField(factory, "messageConverter");

        assertThat(converter).isInstanceOf(SimpleMessageConverter.class);
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        byte[] body = "{not-json".getBytes(StandardCharsets.UTF_8);
        Object converted = converter.fromMessage(new Message(body, properties));
        assertThat(converted).isEqualTo(body);
    }
}