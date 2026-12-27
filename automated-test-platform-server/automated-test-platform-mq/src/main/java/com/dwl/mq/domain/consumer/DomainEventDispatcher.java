package com.dwl.mq.domain.consumer;

import com.dwl.common.util.json.JsonUtils;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_ID;
import static com.dwl.common.constant.common.DomainEventConstant.HEADER_EVENT_TYPE;
import static com.dwl.common.constant.mq.MqConstant.*;

/**
 * 领域事件分发器
 * <p>
 * 统一消费领域事件队列，根据消息头中的事件类型路由到注册的业务处理器
 * <p>
 * 同一事件类型的多个处理器逐个隔离执行：单个处理器异常只记录日志，其余处理器继续执行。
 * 任一处理器失败时释放事件级去重键并把消息拒绝到死信队列，失败处理器可在修复后重放；
 * 已成功的处理器按 eventId + 处理器记独立去重键，重放时只执行失败或未执行的处理器，
 * 避免成功消费方被重复执行。全部处理器成功才确认消息；反序列化失败的死信归档。
 * 没有对应处理器的事件表示平台不关心该事件，直接确认忽略，不进死信。
 * 消费前按事件头中的 eventId 经 Redis SETNX 去重，重复投递直接确认跳过
 * <p>
 * 注意：模型层事件（如 UserCreatedEvent）若需被本分发器反序列化，事件类需提供
 * Jackson 可实例化的构造方式（无参构造或 {@code @JsonCreator}）
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class DomainEventDispatcher {

    /**
     * 已告警过的无处理器事件类型，避免高频事件反复刷日志
     */
    private final Set<String> warnedEventTypes = ConcurrentHashMap.newKeySet();
    /**
     * 事件类型 -> 处理器列表 路由表
     * <p>
     * 同一事件允许多个消费者，例如圈选与摘要补齐都监听分析完成事件
     */
    private final Map<String, List<DomainEventHandler<?>>> handlerMap = new HashMap<>();

    /**
     * 消费去重守卫
     */
    private final DomainEventDedupGuard dedupGuard;

    /**
     * 测试与无 Redis 场景构造函数：跳过去重
     *
     * @param handlers 领域事件处理器列表
     */
    DomainEventDispatcher(List<DomainEventHandler<?>> handlers) {
        this(handlers, null);
    }

    /**
     * 构造函数：收集容器内所有领域事件处理器并建立路由表
     *
     * @param handlers      领域事件处理器列表
     * @param redisTemplate Redis 模板
     */
    @Autowired
    public DomainEventDispatcher(List<DomainEventHandler<?>> handlers, StringRedisTemplate redisTemplate) {
        this.dedupGuard = new DomainEventDedupGuard(redisTemplate);
        // 按 @Order 排序，保证同一事件的多处理器编排顺序（圈选→生成→链路→标签→任务→摘要）
        List<DomainEventHandler<?>> orderedHandlers = new ArrayList<>(
                Objects.isNull(handlers) ? List.of() : handlers);
        AnnotationAwareOrderComparator.sort(orderedHandlers);
        for (DomainEventHandler<?> handler : orderedHandlers) {
            handlerMap.computeIfAbsent(handler.eventType().getSimpleName(), key -> new ArrayList<>())
                    .add(handler);
        }
        log.info("领域事件分发器初始化完成，已注册处理器数量：{}", handlerMap.size());
    }

    /**
     * 消费领域事件并按事件类型分发
     *
     * @param message 原始消息
     * @param channel RabbitMQ 通道 RabbitMQ channel
     * @throws IOException 反序列化或确认异常
     */
    @RabbitListener(queues = DOMAIN_EVENT_QUEUE, containerFactory = LISTENER_CONTAINER_FACTORY)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        Object eventTypeHeader = message.getMessageProperties().getHeader(HEADER_EVENT_TYPE);
        String eventType = Objects.isNull(eventTypeHeader) ? null : eventTypeHeader.toString();
        Object eventIdHeader = message.getMessageProperties().getHeader(HEADER_EVENT_ID);
        String eventId = Objects.isNull(eventIdHeader) ? null : eventIdHeader.toString();
        List<DomainEventHandler<?>> handlers = Objects.isNull(eventType) ? null : handlerMap.get(eventType);
        if (Objects.isNull(handlers) || handlers.isEmpty()) {
            ackIgnoredEvent(channel, deliveryTag, eventType, eventId);
            return;
        }

        Object event;
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            event = JsonUtils.lenientMapper().readValue(body, handlers.get(0).eventType());
        } catch (Exception e) {
            log.error("领域事件反序列化失败，eventType={}, eventId={}, 消息进入死信队列归档",
                    eventType, eventId, e);
            // 反序列化失败说明消息体不可用，不重回队列，避免毒消息循环；队列配置死信交换机后归档
            channel.basicNack(deliveryTag, false, false);
            return;
        }

        if (dedupGuard.isDuplicate(eventId)) {
            log.info("重复领域事件已跳过，eventType={}, eventId={}", eventType, eventId);
            channel.basicAck(deliveryTag, false);
            return;
        }

        // 逐处理器隔离：单个消费方异常不阻断其余消费方；任一失败都不确认，转死信等待重放
        List<String> failedHandlers = dispatchHandlers(handlers, eventId, eventType, event);
        if (!failedHandlers.isEmpty()) {
            // 部分或全部失败都释放事件级去重键：重放同一 eventId 时失败处理器可再次执行；
            // 成功处理器已有独立去重键，不会被重复执行
            dedupGuard.releaseEvent(eventId);
            log.error("领域事件存在失败处理器，消息进入死信队列等待重放：eventType={}, eventId={}, "
                            + "failed={}, total={}, handlers={}",
                    eventType, eventId, failedHandlers.size(), handlers.size(), failedHandlers);
            channel.basicNack(deliveryTag, false, false);
            return;
        }
        channel.basicAck(deliveryTag, false);
    }

    /**
     * 无处理器事件按忽略语义直接确认，每个事件类型仅告警一次
     *
     * @param channel     RabbitMQ 通道
     * @param deliveryTag 投递标签
     * @param eventType   事件类型
     * @param eventId     事件 ID
     * @throws IOException 确认异常
     */
    private void ackIgnoredEvent(Channel channel, long deliveryTag, String eventType, String eventId)
            throws IOException {
        /* 没有处理器代表平台不关心该事件（例如只用于审计的 UserLoginEvent），不属于消费失败：
         * 拒绝到死信只会制造重复死信与人工排查成本，按忽略语义直接确认；
         * 每个事件类型只告警一次，避免高频事件把日志打满 */
        String warnKey = Objects.isNull(eventType) ? DOMAIN_EVENT_UNKNOWN_TYPE : eventType;
        if (warnedEventTypes.add(warnKey)) {
            log.warn("领域事件无对应处理器，已按忽略确认，eventType={}, eventId={}", eventType, eventId);
        } else {
            log.debug("领域事件无对应处理器，已按忽略确认，eventType={}, eventId={}", eventType, eventId);
        }
        channel.basicAck(deliveryTag, false);
    }

    /**
     * 逐处理器分发领域事件，单个处理器异常不阻断其余处理器
     *
     * @param handlers  事件处理器列表
     * @param eventId   事件 ID
     * @param eventType 事件类型
     * @param event     反序列化后的事件对象
     * @return 执行失败的处理器类名列表
     */
    private List<String> dispatchHandlers(List<DomainEventHandler<?>> handlers, String eventId,
                                          String eventType, Object event) {
        List<String> failedHandlers = new ArrayList<>();
        for (DomainEventHandler<?> handler : handlers) {
            if (dedupGuard.isHandlerConsumed(eventId, handler)) {
                log.info("领域事件处理器已成功消费，重放时跳过，eventType={}, eventId={}, handler={}",
                        eventType, eventId, handler.getClass().getSimpleName());
                continue;
            }
            try {
                dispatch(handler, event);
                dedupGuard.markHandlerConsumed(eventId, handler);
            } catch (Exception e) {
                failedHandlers.add(handler.getClass().getSimpleName());
                log.error("领域事件处理器执行失败，eventType={}, eventId={}, handler={}, 继续执行其余处理器",
                        eventType, eventId, handler.getClass().getSimpleName(), e);
            }
        }
        return failedHandlers;
    }

    /**
     * 执行处理器逻辑（类型桥接）
     *
     * @param handler 处理器
     * @param event   事件实例
     */
    @SuppressWarnings("unchecked")
    private void dispatch(DomainEventHandler<?> handler, Object event) {
        ((DomainEventHandler<Object>) handler).handle(event);
    }

    /**
     * 领域事件处理器
     * <p>
     * 业务模块实现本接口并注册为 Spring Bean，即可被分发器自动路由
     *
     * @param <T> 处理的事件类型
     * @Author ByDWL
     */
    public interface DomainEventHandler<T> {

        /**
         * 处理领域事件
         *
         * @param event 领域事件
         */
        void handle(T event);

        /**
         * 声明处理的事件类型（与事件类型路由键对应）
         *
         * @return 事件类型
         */
        Class<T> eventType();

    }

}
