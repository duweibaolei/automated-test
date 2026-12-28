package com.dwl.mq.domain.publisher;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.mq.support.MqTransactionSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_ID;
import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_TYPE;
import static com.dwl.common.constant.mq.MqConstant.DOMAIN_EVENT_EXCHANGE;
import static com.dwl.common.constant.mq.MqConstant.DOMAIN_EVENT_ROUTING_KEY_PREFIX;

/**
 * 基于 RabbitMQ 的领域事件发布器实现
 * <p>
 * 将领域事件发送到领域事件交换机，路由键为 {@code domain.event.{事件类型}}，
 * 并在消息头中携带事件类型与事件标识，供下游分发器路由；
 * 发布失败的事件进入本地补发队列，由定时任务在 MQ 恢复后重投
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class RabbitDomainEventPublisher implements DomainEventPublisher {

    /** 协作依赖：{@link RabbitTemplate} */
    private final RabbitTemplate rabbitTemplate;

    /**
     * 发布失败事件本地补发队列
     */
    private final DomainEventRetryBuffer retryBuffer;

    /**
     * 构造函数
     *
     * @param rabbitTemplate RabbitMQ 操作模板 RabbitMQ template
     * @param retryBuffer    发布失败事件本地补发队列
     */
    public RabbitDomainEventPublisher(RabbitTemplate rabbitTemplate, DomainEventRetryBuffer retryBuffer) {
        this.rabbitTemplate = rabbitTemplate;
        this.retryBuffer = retryBuffer;
    }

    /**
     * 发布实现 MQ 传输契约的领域事件
     * <p>
     * 事务内发布时延迟到提交之后，与执行指令共用同一套事务时机工具
     *
     * @param event 领域事件
     */
    @Override
    public void publish(DomainEvent event) {
        // 事务内发布时延迟到提交之后：消费者必须能读到已落库的聚合根，
        // 否则会出现「消息先到、数据未提交」的竞态；事务回滚时不投递
        MqTransactionSupport.afterCommit(() ->
                send(event.getEventType(), event.getEventId(), event.aggregateId(), event));
    }

    /**
     * 实际发送逻辑：序列化事件并写入事件头
     * <p>
     * 发布失败不向调用方抛出：领域事件属旁路通知，中间件不可用不应回滚已完成的业务事务；
     * 失败事件进入本地补发队列，由定时任务在 MQ 恢复后重新投递
     *
     * @param eventType   事件类型
     * @param eventId     事件唯一标识
     * @param aggregateId 聚合根标识
     * @param payload     事件载荷
     */
    private void send(String eventType, String eventId, String aggregateId, DomainEvent payload) {
        try {
            deliver(eventType, eventId, aggregateId, payload);
        } catch (Exception e) {
            // 仅记录日志不抛出异常：避免 MQ 故障导致业务事务回滚
            retryBuffer.recordPublishFailure();
            boolean buffered = retryBuffer.offer(new PendingDomainEvent(eventType, eventId, aggregateId, payload));
            if (buffered) {
                log.error("领域事件发布失败，已加入本地补发队列，eventType={}, aggregateId={}, eventId={}, reason={}",
                        eventType, aggregateId, eventId, e.getMessage(), e);
            } else {
                log.error("领域事件发布失败且补发队列已满，事件丢失，eventType={}, aggregateId={}, eventId={}, reason={}",
                        eventType, aggregateId, eventId, e.getMessage(), e);
            }
        }
    }

    /**
     * 补发一条暂存事件
     * <p>
     * 由定时补发任务调用；成功返回 true，失败保留在队列等待下一轮
     *
     * @param pending 待补发事件
     * @return 补发成功返回 true
     */
    public boolean resend(PendingDomainEvent pending) {
        try {
            deliver(pending.eventType(), pending.eventId(), pending.aggregateId(), pending.payload());
            return true;
        } catch (Exception e) {
            log.warn("领域事件补发失败，保留待下一轮，eventType={}, eventId={}, reason={}",
                    pending.eventType(), pending.eventId(), e.getMessage());
            return false;
        }
    }

    /**
     * 投递事件并写入事件头
     *
     * @param eventType   事件类型
     * @param eventId     事件唯一标识
     * @param aggregateId 聚合根标识
     * @param payload     事件载荷
     */
    private void deliver(String eventType, String eventId, String aggregateId, Object payload) {
        String routingKey = DOMAIN_EVENT_ROUTING_KEY_PREFIX + eventType;
        rabbitTemplate.convertAndSend(
                DOMAIN_EVENT_EXCHANGE,
                routingKey,
                payload,
                message -> {
                    message.getMessageProperties().setHeader(HEADER_EVENT_TYPE, eventType);
                    message.getMessageProperties().setHeader(HEADER_EVENT_ID, eventId);
                    return message;
                });
        log.info("领域事件已发布，eventType={}, aggregateId={}, eventId={}, routingKey={}",
                eventType, aggregateId, eventId, routingKey);
    }

}
