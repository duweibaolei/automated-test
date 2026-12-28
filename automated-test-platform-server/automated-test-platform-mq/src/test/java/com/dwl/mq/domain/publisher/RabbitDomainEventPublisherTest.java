package com.dwl.mq.domain.publisher;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.mq.config.DomainEventPublishProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 领域事件发布失败补发测试
 * <p>
 * 覆盖正常发布、失败入队、MQ 恢复后定时补发成功与补发队列容量上限
 *
 * @Author ByDWL
 */
class RabbitDomainEventPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    private final DomainEventPublishProperties properties = new DomainEventPublishProperties();

    private DomainEventRetryBuffer retryBuffer;
    private RabbitDomainEventPublisher publisher;

    /**
     * 构造发布器与补发队列
     */
    @BeforeEach
    void setUp() {
        retryBuffer = newRetryBuffer();
        publisher = new RabbitDomainEventPublisher(rabbitTemplate, retryBuffer);
    }

    /**
     * 清理事务同步注册，避免污染其他用例
     */
    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    /**
     * 无事务时立即发布，成功后不进入补发队列
     */
    @Test
    void shouldPublishImmediatelyWithoutTransaction() {
        publisher.publish(event());

        verify(rabbitTemplate, times(1)).convertAndSend(
                anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
        assertThat(retryBuffer.size()).isZero();
    }

    /**
     * 事务激活时发布延迟到提交之后，提交前不投递
     */
    @Test
    @DisplayName("事务提交后才投递领域事件")
    void shouldDeferPublishUntilCommit() {
        TransactionSynchronizationManager.initSynchronization();
        publisher.publish(event());

        verify(rabbitTemplate, never()).convertAndSend(
                anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));

        List<TransactionSynchronization> synchronizations =
                TransactionSynchronizationManager.getSynchronizations();
        assertThat(synchronizations).hasSize(1);
        synchronizations.get(0).afterCommit();

        verify(rabbitTemplate, times(1)).convertAndSend(
                anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
        assertThat(retryBuffer.size()).isZero();
    }

    /**
     * 事务回滚时不执行 afterCommit 回调，事件不投递也不入补发队列
     */
    @Test
    @DisplayName("事务回滚时不投递领域事件")
    void shouldNotPublishWhenTransactionRollsBack() {
        TransactionSynchronizationManager.initSynchronization();
        publisher.publish(event());

        /* 模拟回滚：直接清理同步而不触发 afterCommit */
        TransactionSynchronizationManager.clearSynchronization();

        verify(rabbitTemplate, never()).convertAndSend(
                anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
        assertThat(retryBuffer.size()).isZero();
    }

    /**
     * 发布失败不向业务抛出，事件进入本地补发队列
     */
    @Test
    void shouldBufferEventWhenPublishFails() {
        doThrow(new AmqpException("MQ 不可用")).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));

        assertThatCode(() -> publisher.publish(event())).doesNotThrowAnyException();
        assertThat(retryBuffer.size()).isEqualTo(1);
    }

    /**
     * MQ 恢复后定时补发应重投成功并移出队列
     */
    @Test
    void shouldRepublishBufferedEventAfterMqRecovers() {
        doThrow(new AmqpException("MQ 不可用")).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
        publisher.publish(event());
        reset(rabbitTemplate);

        DomainEventRetryScheduler scheduler = new DomainEventRetryScheduler(retryBuffer, publisher);
        int succeeded = scheduler.retryOnce();

        assertThat(succeeded).isEqualTo(1);
        assertThat(retryBuffer.size()).isZero();
        verify(rabbitTemplate, times(1)).convertAndSend(
                anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
    }

    /**
     * 补发队列达到容量上限后拒绝新事件，避免无限占用内存
     */
    @Test
    void shouldRejectEventWhenBufferIsFull() {
        properties.setMaxPending(1);
        retryBuffer = newRetryBuffer();

        assertThat(retryBuffer.offer(pending("event-1"))).isTrue();
        assertThat(retryBuffer.offer(pending("event-2"))).isFalse();
        assertThat(retryBuffer.size()).isEqualTo(1);
    }

    /**
     * 构造带模拟 Redis 与指标注册表的待补发队列
     *
     * @return 待补发队列
     */
    private DomainEventRetryBuffer newRetryBuffer() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.opsForHash()).thenReturn(mock(HashOperations.class));
        return new DomainEventRetryBuffer(properties, redisTemplate, new SimpleMeterRegistry());
    }

    /**
     * 构造测试用领域事件
     *
     * @return 领域事件
     */
    private DomainEvent event() {
        return new DomainEvent() {
        };
    }

    /**
     * 构造指定标识的待补发事件
     *
     * @param eventId 事件标识
     * @return 待补发事件
     */
    private PendingDomainEvent pending(String eventId) {
        return new PendingDomainEvent("TaskCompletedEvent", eventId, "1", event());
    }
}
