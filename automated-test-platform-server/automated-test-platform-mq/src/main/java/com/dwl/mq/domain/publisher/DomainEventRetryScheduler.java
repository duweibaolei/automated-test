package com.dwl.mq.domain.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 领域事件补发任务
 * <p>
 * 周期重投本地补发队列中的失败事件：MQ 恢复后任务完成事件与令牌驱逐事件可自动补齐，
 * 无需人工重放；每轮记录补发成功数与剩余数，便于发现持续失败
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DomainEventRetryScheduler {

    /** 协作依赖：{@link DomainEventRetryBuffer} */
    private final DomainEventRetryBuffer retryBuffer;
    /** 协作依赖：{@link RabbitDomainEventPublisher} */
    private final RabbitDomainEventPublisher domainEventPublisher;

    /**
     * 定时补发暂存的领域事件
     */
    @Scheduled(fixedDelayString = "${atp.mq.domain-event.retry-interval-ms:30000}")
    public void retryPending() {
        retryOnce();
    }

    /**
     * 执行一轮补发
     *
     * @return 本轮补发成功的事件数
     */
    public int retryOnce() {
        List<PendingDomainEvent> pending = retryBuffer.snapshot();
        if (pending.isEmpty()) {
            return 0;
        }
        int succeeded = 0;
        for (PendingDomainEvent event : pending) {
            if (domainEventPublisher.resend(event)) {
                retryBuffer.remove(event.eventId());
                retryBuffer.recordRetrySucceeded();
                succeeded++;
            } else {
                retryBuffer.recordRetryFailed();
            }
        }
        if (succeeded > 0) {
            log.info("领域事件补发完成：succeeded={}，remaining={}", succeeded, retryBuffer.size());
        }
        if (retryBuffer.size() > 0) {
            log.warn("领域事件补发仍有失败：remaining={}", retryBuffer.size());
        }
        return succeeded;
    }
}
