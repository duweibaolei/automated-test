package com.dwl.mq.domain.consumer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Objects;

import static com.dwl.common.constant.mq.MqConstant.DOMAIN_EVENT_DEDUP_TTL;
import static com.dwl.common.constant.mq.MqConstant.DOMAIN_EVENT_HANDLER_DEDUP_SEPARATOR;
import static com.dwl.common.constant.system.RedisKey.DOMAIN_EVENT_DEDUP_KEY;

/**
 * 领域事件消费去重守卫
 * <p>
 * 按 eventId 事件级去重并记录处理器级成功消费标记；Redis 为空或异常时不阻断正常业务
 *
 * @Author ByDWL
 */
@Slf4j
class DomainEventDedupGuard {

    /** Redis 模板，为空时跳过去重 */
    private final StringRedisTemplate redisTemplate;

    /**
     * 创建去重守卫
     *
     * @param redisTemplate Redis 模板，可为空
     */
    DomainEventDedupGuard(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 按 eventId 判断是否重复并登记本次消费
     * <p>
     * 使用 Redis SETNX 原子占位，占位成功即首次消费；Redis 不可用时按首次消费处理，
     * 去重失败不能阻断正常业务
     *
     * @param eventId 事件唯一标识
     * @return 是否重复
     */
    boolean isDuplicate(String eventId) {
        if (Objects.isNull(redisTemplate) || Objects.isNull(eventId) || eventId.isBlank()) {
            return false;
        }
        try {
            Boolean first = redisTemplate.opsForValue()
                    .setIfAbsent(DOMAIN_EVENT_DEDUP_KEY + eventId, "1", DOMAIN_EVENT_DEDUP_TTL);
            return Boolean.FALSE.equals(first);
        } catch (Exception e) {
            log.warn("领域事件去重检查失败，按首次消费处理：eventId={}, reason={}", eventId, e.getMessage());
            return false;
        }
    }

    /**
     * 释放去重占位，供死信重放
     *
     * @param eventId 事件唯一标识
     */
    void releaseEvent(String eventId) {
        if (Objects.isNull(redisTemplate) || Objects.isNull(eventId) || eventId.isBlank()) {
            return;
        }
        try {
            redisTemplate.delete(DOMAIN_EVENT_DEDUP_KEY + eventId);
        } catch (Exception e) {
            log.warn("领域事件去重占位释放失败：eventId={}, reason={}", eventId, e.getMessage());
        }
    }

    /**
     * 判断处理器是否已成功消费过当前事件
     * <p>
     * Redis 不可用时按未消费处理，重放会再次执行处理器，由处理器自身幂等兜底
     *
     * @param eventId 事件唯一标识
     * @param handler 事件处理器
     * @return 已成功消费返回 true
     */
    boolean isHandlerConsumed(String eventId, DomainEventDispatcher.DomainEventHandler<?> handler) {
        if (Objects.isNull(redisTemplate) || Objects.isNull(eventId) || eventId.isBlank()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(handlerKey(eventId, handler)));
        } catch (Exception e) {
            log.warn("领域事件处理器去重检查失败，按未消费处理：eventId={}, handler={}, reason={}",
                    eventId, handler.getClass().getSimpleName(), e.getMessage());
            return false;
        }
    }

    /**
     * 登记处理器已成功消费当前事件
     *
     * @param eventId 事件唯一标识
     * @param handler 事件处理器
     */
    void markHandlerConsumed(String eventId, DomainEventDispatcher.DomainEventHandler<?> handler) {
        if (Objects.isNull(redisTemplate) || Objects.isNull(eventId) || eventId.isBlank()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(handlerKey(eventId, handler), "1", DOMAIN_EVENT_DEDUP_TTL);
        } catch (Exception e) {
            log.warn("领域事件处理器消费登记失败：eventId={}, handler={}, reason={}",
                    eventId, handler.getClass().getSimpleName(), e.getMessage());
        }
    }

    /**
     * 构造处理器级去重键
     *
     * @param eventId 事件唯一标识
     * @param handler 事件处理器
     * @return 去重键
     */
    private String handlerKey(String eventId, DomainEventDispatcher.DomainEventHandler<?> handler) {
        return DOMAIN_EVENT_DEDUP_KEY + eventId + DOMAIN_EVENT_HANDLER_DEDUP_SEPARATOR
                + handler.getClass().getName();
    }
}