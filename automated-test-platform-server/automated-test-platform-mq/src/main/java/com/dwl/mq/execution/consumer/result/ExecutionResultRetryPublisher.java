package com.dwl.mq.execution.consumer.result;

import com.dwl.mq.config.ExecutionResultRetryProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.dwl.common.constant.mq.MqConstant.EXECUTION_RESULT_RETRY_COUNT_HEADER;
import static com.dwl.common.constant.mq.MqConstant.EXECUTION_RESULT_RETRY_DELAY_QUEUE_PREFIX;

/**
 * 执行结果重试投递器
 * <p>
 * 受理失败且仍在重试预算内时，把原始报文按对应退避档位投递到结果重试延迟队列，
 * 队列 TTL 到期后经死信路由回到结果队列重新消费；重投只复制报文与必要属性，
 * 通过消息头记录已投递次数，便于定位与预算判定
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutionResultRetryPublisher {

    /**
     * 默认交换机（按队列名直接路由）
     */
    private static final String DEFAULT_EXCHANGE = "";

    private final RabbitTemplate rabbitTemplate;
    private final ExecutionResultRetryProperties properties;

    /**
     * 按退避档位重投一条受理失败的结果消息
     * <p>
     * 重投发送失败不得冒泡出监听器：容器手动 ACK 下异常会触发立即重投形成热循环，
     * 此时返回 false，由调用方按不可恢复失败落失败记录并进死信
     *
     * @param message 原始消息
     * @param attempt 本次投递序号，首投为 1
     * @return true 表示已重投，false 表示没有重试预算或重投发送失败需要直接进入死信
     */
    public boolean republishForRetry(Message message, int attempt) {
        if (!properties.retryable(attempt)) {
            return false;
        }
        long delayMs = properties.resolveDelayMs(attempt);
        String queue = EXECUTION_RESULT_RETRY_DELAY_QUEUE_PREFIX + (delayMs / 1000);
        MessageProperties source = message.getMessageProperties();
        MessageProperties target = new MessageProperties();
        target.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        target.setContentType(source.getContentType());
        target.setContentEncoding(source.getContentEncoding());
        if (Objects.nonNull(source.getMessageId())) {
            target.setMessageId(source.getMessageId());
        }
        target.setHeader(EXECUTION_RESULT_RETRY_COUNT_HEADER, attempt);
        try {
            rabbitTemplate.send(DEFAULT_EXCHANGE, queue, new Message(message.getBody(), target));
        } catch (Exception e) {
            /* 重投发送失败转为不重投：由监听器落失败记录并 basicNack 进死信，
             * 避免同一消息被无间隔反复重投打满 CPU 与日志 */
            log.error("执行结果重投发送失败，转死信处理：queue={}，attempt={}，reason={}",
                    queue, attempt, e.getMessage(), e);
            return false;
        }
        log.warn("执行结果受理失败，已按退避档位重投：queue={}，delayMs={}，attempt={}",
                queue, delayMs, attempt);
        return true;
    }
}
