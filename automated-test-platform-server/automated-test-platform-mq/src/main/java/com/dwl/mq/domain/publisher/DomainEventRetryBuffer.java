package com.dwl.mq.domain.publisher;

import com.dwl.mq.config.DomainEventPublishProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 领域事件本地补发队列
 * <p>
 * 发布失败的事件按 eventId 暂存于进程内，由定时补发任务重投；容量受配置限制，
 * 写满后拒绝入队并由调用方记录错误，避免 MQ 长时间不可用时无限占用内存
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        领域事件本地补发队列
        
        发布失败的事件按 eventId 暂存于进程内，由定时补发任务重投；容量受配置限制，写满后拒绝入队并由调用方记录错误，避免 MQ 长时间不可用时无限占用内存
        """)
public class DomainEventRetryBuffer {

    /**
     * 待补发领域事件，按 eventId 暂存
     */
    private final Map<String, PendingDomainEvent> pending = new ConcurrentHashMap<>();

    /**
     * 补发队列容量上限
     */
    private final int maxPending;

    /**
     * 构造函数
     *
     * @param properties 领域事件发布配置
     */
    public DomainEventRetryBuffer(DomainEventPublishProperties properties) {
        this.maxPending = properties.getMaxPending();
    }

    /**
     * 登记一条发布失败的事件
     *
     * @param event 待补发事件
     * @return 入队成功返回 true；队列已满返回 false
     */
    public boolean offer(PendingDomainEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.eventId())) {
            return false;
        }
        if (pending.size() >= maxPending) {
            return false;
        }
        pending.putIfAbsent(event.eventId(), event);
        return true;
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
        if (Objects.nonNull(eventId)) {
            pending.remove(eventId);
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
}
