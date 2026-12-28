package com.dwl.mq.domain.publisher;

import com.dwl.model.domain.system.event.UserStatusChangedEvent;
import com.dwl.mq.config.DomainEventPublishProperties;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 领域事件补发队列持久化与指标测试
 * <p>
 * 覆盖 Redis 待补发记录恢复、补发成功清理、容量满与补发失败指标及非法记录清理
 *
 * @Author ByDWL
 */
class DomainEventRetryBufferPersistenceTest {

    private final Map<Object, Object> store = new LinkedHashMap<>();

    private final DomainEventPublishProperties properties = new DomainEventPublishProperties();

    private StringRedisTemplate redisTemplate;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        HashOperations<String, Object, Object> hashOps = mock(HashOperations.class);
        when(redisTemplate.opsForHash()).thenReturn(hashOps);
        doAnswer(invocation -> {
            store.put(invocation.getArgument(1), invocation.getArgument(2));
            return null;
        }).when(hashOps).put(anyString(), any(), any());
        when(hashOps.entries(anyString())).thenAnswer(invocation -> new LinkedHashMap<>(store));
        doAnswer(invocation -> {
            long removed = 0L;
            Object[] arguments = invocation.getArguments();
            for (int i = 1; i < arguments.length; i++) {
                if (arguments[i] instanceof Object[] keys) {
                    for (Object key : keys) {
                        removed += store.remove(key) == null ? 0 : 1;
                    }
                } else if (store.remove(arguments[i]) != null) {
                    removed++;
                }
            }
            return removed;
        }).when(hashOps).delete(anyString(), any(Object[].class));
        when(hashOps.size(anyString())).thenAnswer(invocation -> (long) store.size());
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);
        when(redisTemplate.delete(anyString())).thenAnswer(invocation -> {
            store.clear();
            return true;
        });
    }

    /**
     * 发布失败写入 Redis，进程重建后恢复待补发事件并成功补发
     */
    @Test
    void shouldRestoreBufferedEventFromRedisAfterRestart() {
        properties.setRetryTtlMs(Duration.ofDays(3).toMillis());
        MeterRegistry firstRegistry = new SimpleMeterRegistry();
        DomainEventRetryBuffer firstBuffer = new DomainEventRetryBuffer(properties, redisTemplate, firstRegistry);
        RabbitTemplate failedMq = mock(RabbitTemplate.class);
        doThrow(new AmqpException("MQ 不可用")).when(failedMq)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
        RabbitDomainEventPublisher firstPublisher = new RabbitDomainEventPublisher(failedMq, firstBuffer);
        UserStatusChangedEvent event = new UserStatusChangedEvent(1001L, "tester", 1, 0);

        firstPublisher.publish(event);

        assertThat(firstBuffer.size()).isEqualTo(1);
        assertThat(store).containsKey(event.getEventId());
        assertThat(firstRegistry.get("atp.mq.domain_event.publish.failed").counter().count()).isEqualTo(1.0);
        verify(redisTemplate).expire("atp:domain:event:retry", Duration.ofDays(3));

        MeterRegistry restoredRegistry = new SimpleMeterRegistry();
        DomainEventRetryBuffer restored = new DomainEventRetryBuffer(properties, redisTemplate, restoredRegistry);
        restored.restoreFromRedis();

        assertThat(restored.size()).isEqualTo(1);
        PendingDomainEvent pending = restored.snapshot().get(0);
        assertThat(pending.eventId()).isEqualTo(event.getEventId());
        assertThat(pending.payload()).isInstanceOf(UserStatusChangedEvent.class);
        UserStatusChangedEvent restoredPayload = (UserStatusChangedEvent) pending.payload();
        assertThat(restoredPayload.getUserId()).isEqualTo(1001L);
        assertThat(restoredPayload.getUsername()).isEqualTo("tester");
        assertThat(restoredPayload.getNewStatus()).isZero();

        RabbitTemplate recoveredMq = mock(RabbitTemplate.class);
        DomainEventRetryScheduler scheduler = new DomainEventRetryScheduler(
                restored, new RabbitDomainEventPublisher(recoveredMq, restored));
        assertThat(scheduler.retryOnce()).isEqualTo(1);
        assertThat(restored.size()).isZero();
        assertThat(store).isEmpty();
        assertThat(restoredRegistry.get("atp.mq.domain_event.retry.succeeded").counter().count()).isEqualTo(1.0);
        verify(recoveredMq, times(1)).convertAndSend(
                eq("atp.domain.event.exchange"),
                eq("domain.event.UserStatusChangedEvent"),
                any(UserStatusChangedEvent.class),
                any(MessagePostProcessor.class));
    }

    /**
     * 队列满与补发失败应计入指标，恢复时清理非法 Redis 记录
     */
    @Test
    void shouldExposeMetricsAndCleanCorruptRedisRecord() {
        properties.setMaxPending(1);
        MeterRegistry registry = new SimpleMeterRegistry();
        DomainEventRetryBuffer buffer = new DomainEventRetryBuffer(properties, redisTemplate, registry);
        UserStatusChangedEvent first = new UserStatusChangedEvent(2001L, "first", 1, 0);
        UserStatusChangedEvent second = new UserStatusChangedEvent(2002L, "second", 1, 0);

        assertThat(buffer.offer(new PendingDomainEvent(
                "UserStatusChangedEvent", first.getEventId(), "2001", first))).isTrue();
        assertThat(buffer.offer(new PendingDomainEvent(
                "UserStatusChangedEvent", second.getEventId(), "2002", second))).isFalse();
        assertThat(registry.get("atp.mq.domain_event.pending").gauge().value()).isEqualTo(1.0);
        assertThat(registry.get("atp.mq.domain_event.buffer.dropped").counter().count()).isEqualTo(1.0);

        RabbitTemplate failedMq = mock(RabbitTemplate.class);
        doThrow(new AmqpException("MQ 仍不可用")).when(failedMq)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
        DomainEventRetryScheduler scheduler =
                new DomainEventRetryScheduler(buffer, new RabbitDomainEventPublisher(failedMq, buffer));
        assertThat(scheduler.retryOnce()).isZero();
        assertThat(registry.get("atp.mq.domain_event.retry.failed").counter().count()).isEqualTo(1.0);
        assertThat(buffer.size()).isEqualTo(1);

        store.put("broken-event-id", "{not-json");
        DomainEventRetryBuffer restored = new DomainEventRetryBuffer(
                new DomainEventPublishProperties(), redisTemplate, new SimpleMeterRegistry());
        restored.restoreFromRedis();

        assertThat(store).doesNotContainKey("broken-event-id");
        assertThat(restored.size()).isEqualTo(1);
    }
}