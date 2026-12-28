package com.dwl.mq.domain.publisher;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.mq.config.DomainEventPublishProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import static com.dwl.common.constant.system.RedisKey.DOMAIN_EVENT_RETRY_KEY;

/**
 * 领域事件本地补发队列
 * <p>
 * 发布失败的事件按 eventId 暂存于进程内，并同步写入 Redis 哈希保留，进程重启后可从 Redis 恢复；
 * 容量受配置限制，写满后拒绝入队并记录错误与指标，避免 MQ 长时间不可用时无限占用内存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        领域事件本地补发队列
        
        发布失败的事件按 eventId 暂存于进程内，并同步写入 Redis 哈希保留，进程重启后可从 Redis 恢复；
        容量受配置限制，写满后拒绝入队并记录错误与指标，避免 MQ 长时间不可用时无限占用内存
        """)
public class DomainEventRetryBuffer {

    /**
     * 待补发事件持久化编解码器
     */
    private static final ObjectMapper OBJECT_MAPPER = JsonUtils.lenientMapper();

    /**
     * 待补发领域事件，按 eventId 暂存
     */
    private final Map<String, PendingDomainEvent> pending = new ConcurrentHashMap<>();

    /**
     * 补发队列容量上限
     */
    private final int maxPending;

    /**
     * 待补发事件在 Redis 中的保留时长
     */
    private final Duration retryTtl;

    /**
     * Redis 模板，用于持久化待补发事件
     */
    private final StringRedisTemplate redisTemplate;

    /**
     * 发布失败事件计数
     */
    private final Counter publishFailedCounter;

    /**
     * 补发成功事件计数
     */
    private final Counter retrySucceededCounter;

    /**
     * 补发失败事件计数
     */
    private final Counter retryFailedCounter;

    /**
     * 补发队列满或非法事件丢弃计数
     */
    private final Counter droppedCounter;

    /**
     * 补发事件持久化失败计数
     */
    private final Counter persistenceFailedCounter;

    /**
     * 构造函数
     *
     * @param properties    领域事件发布配置
     * @param redisTemplate Redis 模板
     * @param meterRegistry 指标注册表，可为空，为空时使用内存注册表
     */
    public DomainEventRetryBuffer(DomainEventPublishProperties properties,
                                  StringRedisTemplate redisTemplate,
                                  MeterRegistry meterRegistry) {
        this.maxPending = properties.getMaxPending();
        long ttlMs = properties.getRetryTtlMs();
        this.retryTtl = Duration.ofMillis(ttlMs > 0 ? ttlMs : 604800000L);
        this.redisTemplate = redisTemplate;
        MeterRegistry registry = Objects.isNull(meterRegistry) ? new SimpleMeterRegistry() : meterRegistry;
        Gauge.builder("atp.mq.domain_event.pending", this, DomainEventRetryBuffer::size)
                .description("领域事件补发队列当前待补发数量")
                .register(registry);
        this.publishFailedCounter = Counter.builder("atp.mq.domain_event.publish.failed")
                .description("领域事件首次发布失败计数")
                .register(registry);
        this.retrySucceededCounter = Counter.builder("atp.mq.domain_event.retry.succeeded")
                .description("领域事件补发成功计数")
                .register(registry);
        this.retryFailedCounter = Counter.builder("atp.mq.domain_event.retry.failed")
                .description("领域事件补发失败计数")
                .register(registry);
        this.droppedCounter = Counter.builder("atp.mq.domain_event.buffer.dropped")
                .description("领域事件补发队列满或非法事件丢弃计数")
                .register(registry);
        this.persistenceFailedCounter = Counter.builder("atp.mq.domain_event.persistence.failed")
                .description("领域事件补发记录持久化失败计数")
                .register(registry);
    }

    /**
     * 启动时从 Redis 恢复待补发事件
     */
    @PostConstruct
    public void restoreFromRedis() {
        if (Objects.isNull(redisTemplate)) {
            return;
        }
        try {
            Map<Object, Object> entries = redisTemplate.opsForHash().entries(DOMAIN_EVENT_RETRY_KEY);
            if (entries.isEmpty()) {
                return;
            }
            int restored = 0;
            for (Map.Entry<Object, Object> entry : entries.entrySet()) {
                String field = Objects.toString(entry.getKey(), null);
                String json = Objects.toString(entry.getValue(), null);
                PendingDomainEvent event = deserialize(json);
                if (Objects.isNull(event) || !Objects.equals(field, event.eventId())) {
                    log.warn("领域事件补发记录非法，已清理：field={}", field);
                    redisTemplate.opsForHash().delete(DOMAIN_EVENT_RETRY_KEY, field);
                    continue;
                }
                pending.put(event.eventId(), event);
                restored++;
            }
            log.info("领域事件补发队列已从 Redis 恢复：count={}", restored);
        } catch (Exception e) {
            log.error("领域事件补发队列从 Redis 恢复失败，reason={}", e.getMessage(), e);
        }
    }

    /**
     * 登记一条发布失败的事件
     *
     * @param event 待补发事件
     * @return 入队成功返回 true；队列已满返回 false
     */
    public boolean offer(PendingDomainEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.eventId())) {
            droppedCounter.increment();
            return false;
        }
        synchronized (this) {
            if (pending.containsKey(event.eventId())) {
                return true;
            }
            if (pending.size() >= maxPending) {
                droppedCounter.increment();
                return false;
            }
            pending.put(event.eventId(), event);
            persist(event);
            return true;
        }
    }

    /**
     * 读取当前待补发事件快照
     *
     * @return 待补发事件列表
     */
    public List<PendingDomainEvent> snapshot() {
        return List.copyOf(pending.values());
    }

    /**
     * 移除已补发成功的事件
     *
     * @param eventId 事件唯一标识
     */
    public void remove(String eventId) {
        if (Objects.isNull(eventId)) {
            return;
        }
        synchronized (this) {
            pending.remove(eventId);
            if (Objects.isNull(redisTemplate)) {
                return;
            }
            try {
                redisTemplate.opsForHash().delete(DOMAIN_EVENT_RETRY_KEY, eventId);
                Long remaining = redisTemplate.opsForHash().size(DOMAIN_EVENT_RETRY_KEY);
                if (Objects.isNull(remaining) || remaining == 0L) {
                    redisTemplate.delete(DOMAIN_EVENT_RETRY_KEY);
                }
            } catch (Exception e) {
                persistenceFailedCounter.increment();
                log.error("领域事件补发记录清理失败，eventId={}, reason={}", eventId, e.getMessage(), e);
            }
        }
    }

    /**
     * 当前待补发事件数量
     *
     * @return 待补发数量
     */
    public int size() {
        return pending.size();
    }

    /**
     * 记录一次领域事件首次发布失败
     */
    public void recordPublishFailure() {
        publishFailedCounter.increment();
    }

    /**
     * 记录一次领域事件补发成功
     */
    public void recordRetrySucceeded() {
        retrySucceededCounter.increment();
    }

    /**
     * 记录一次领域事件补发失败
     */
    public void recordRetryFailed() {
        retryFailedCounter.increment();
    }

    /**
     * 写入 Redis 哈希，失败时保留内存记录并记录错误
     *
     * @param event 待补发事件
     */
    private void persist(PendingDomainEvent event) {
        if (Objects.isNull(redisTemplate)) {
            return;
        }
        try {
            StoredPendingEvent stored = new StoredPendingEvent(
                    event.eventType(),
                    event.eventId(),
                    event.aggregateId(),
                    event.payload().getClass().getName(),
                    OBJECT_MAPPER.writerFor(event.payload().getClass()).writeValueAsString(event.payload()));
            redisTemplate.opsForHash().put(
                    DOMAIN_EVENT_RETRY_KEY, event.eventId(), OBJECT_MAPPER.writeValueAsString(stored));
            redisTemplate.expire(DOMAIN_EVENT_RETRY_KEY, retryTtl);
        } catch (Exception e) {
            persistenceFailedCounter.increment();
            log.error("领域事件补发记录写入 Redis 失败，仅保留进程内记录：eventId={}, reason={}",
                    event.eventId(), e.getMessage(), e);
        }
    }

    /**
     * 反序列化待补发事件
     *
     * @param json Redis 中保存的事件 JSON
     * @return 待补发事件；JSON 非法或载荷类型不合法时返回 null
     */
    private PendingDomainEvent deserialize(String json) {
        if (Objects.isNull(json) || json.isBlank()) {
            return null;
        }
        try {
            StoredPendingEvent stored = OBJECT_MAPPER.readValue(json, StoredPendingEvent.class);
            if (Objects.isNull(stored.payloadType()) || Objects.isNull(stored.payloadJson())) {
                return null;
            }
            Class<?> payloadClass = Class.forName(stored.payloadType());
            if (!DomainEvent.class.isAssignableFrom(payloadClass)) {
                return null;
            }
            DomainEvent payload = (DomainEvent) OBJECT_MAPPER.readValue(stored.payloadJson(), payloadClass);
            return new PendingDomainEvent(
                    stored.eventType(), stored.eventId(), stored.aggregateId(), payload);
        } catch (Exception e) {
            log.warn("领域事件补发记录反序列化失败，reason={}", e.getMessage());
            return null;
        }
    }

    /**
     * 待补发事件持久化结构
     *
     * @param eventType   事件类型
     * @param eventId     事件唯一标识
     * @param aggregateId 聚合根标识
     * @param payloadType 事件载荷具体类型
     * @param payloadJson 事件载荷 JSON
     * @Author ByDWL
     */
    private record StoredPendingEvent(String eventType,
                                      String eventId,
                                      String aggregateId,
                                      String payloadType,
                                      String payloadJson) {
    }
}