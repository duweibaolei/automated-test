package com.dwl.mq.execution.consumer;

import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.execution.port.debug.DebugStepResultPort;
import com.dwl.model.domain.execution.port.result.ExecutionResultPort;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.FailureType;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.Outcome;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureRecorder;
import com.dwl.mq.execution.consumer.result.ExecutionResultRetryPublisher;
import com.dwl.mq.execution.message.ExecutionResultMessage;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

import static com.dwl.common.constant.mq.MqConstant.*;
import static com.dwl.common.util.text.TextUtils.trimAndTruncate;
import static com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.Disposition.RETRY;

/**
 * 执行结果消息监听器
 * <p>
 * 消费执行节点回传的结果，手动 ACK。报文无法解析或缺失执行记录 ID 时直接进入死信并记录失败，
 * 不做重试；受理失败按异常类型分级：可恢复异常在重试预算内按退避档位重投，耗尽或不可恢复时
 * 进入死信并记录失败。按执行记录 ID 的幂等由 ExecutionResultPort 实现保证；携带调试会话 ID
 * 的消息改走 DebugStepResultPort，绝不写入任务执行记录
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class ExecutionResultListener {

    /**
     * 首投的投递序号
     */
    private static final int FIRST_ATTEMPT = 1;

    /**
     * 事件 ID 最大长度，与失败记录字段长度一致
     */
    private static final int MAX_EVENT_ID_LENGTH = 64;

    private final ExecutionResultPort executionResultPort;

    /**
     * 单步调试结果受理端口
     */
    private final DebugStepResultPort debugStepResultPort;

    /**
     * 受理失败分类器
     */
    private final ExecutionResultFailureClassifier failureClassifier;

    /**
     * 受理失败重试投递器
     */
    private final ExecutionResultRetryPublisher retryPublisher;

    /**
     * 受理失败记录器
     */
    private final ExecutionResultFailureRecorder failureRecorder;

    /**
     * 构造函数
     *
     * @param executionResultPort 执行结果受理端口
     * @param debugStepResultPort 调试结果受理端口
     * @param failureClassifier   受理失败分类器
     * @param retryPublisher      重试投递器
     * @param failureRecorder     失败记录器
     */
    public ExecutionResultListener(ExecutionResultPort executionResultPort,
                                   DebugStepResultPort debugStepResultPort,
                                   ExecutionResultFailureClassifier failureClassifier,
                                   ExecutionResultRetryPublisher retryPublisher,
                                   ExecutionResultFailureRecorder failureRecorder) {
        this.executionResultPort = executionResultPort;
        this.debugStepResultPort = debugStepResultPort;
        this.failureClassifier = failureClassifier;
        this.retryPublisher = retryPublisher;
        this.failureRecorder = failureRecorder;
    }

    /**
     * 消费执行结果消息
     *
     * @param message 原始消息
     * @param channel RabbitMQ 通道
     * @throws IOException 确认异常
     */
    @RabbitListener(queues = EXECUTION_TASK_RESULT_QUEUE,
            containerFactory = LISTENER_CONTAINER_FACTORY)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        int attempt = resolveAttempt(message);
        ExecutionResultMessage result;
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            result = JsonUtils.lenientMapper().readValue(body, ExecutionResultMessage.class);
        } catch (Exception e) {
            // 毒消息不重试：重投只会重复失败，直接进入死信并留痕
            failureRecorder.record(FailureType.POISON, null, resolveEventId(message), e, attempt);
            channel.basicNack(deliveryTag, false, false);
            return;
        }

        if (Objects.isNull(result.getDebugSessionId()) && Objects.isNull(result.getExecutionId())) {
            // 缺少执行记录 ID 无法受理，立即死信留痕
            failureRecorder.record(FailureType.UNROUTABLE, null, resolveEventId(message), null, attempt);
            channel.basicNack(deliveryTag, false, false);
            return;
        }

        try {
            if (Objects.nonNull(result.getDebugSessionId())) {
                debugStepResultPort.accept(result.toDebugResultData());
            } else {
                executionResultPort.accept(result.toResultData());
            }
        } catch (Exception e) {
            Outcome outcome = failureClassifier.classify(e);
            if (RETRY == outcome.disposition() && retryPublisher.republishForRetry(message, attempt)) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            failureRecorder.record(outcome.type(), result.getExecutionId(),
                    resolveEventId(message), e, attempt);
            channel.basicNack(deliveryTag, false, false);
            return;
        }
        channel.basicAck(deliveryTag, false);
    }

    /**
     * 解析本次投递序号
     * <p>
     * 重投时消息头带已投递次数，本次投递序号为其加一；首投没有该消息头
     *
     * @param message 原始消息
     * @return 投递序号，首投为 1
     */
    private int resolveAttempt(Message message) {
        Object value = message.getMessageProperties().getHeaders().get(EXECUTION_RESULT_RETRY_COUNT_HEADER);
        if (value instanceof Number number) {
            return number.intValue() + 1;
        }
        return FIRST_ATTEMPT;
    }

    /**
     * 解析消息事件 ID
     * <p>
     * 优先取消息 ID，缺失时生成一个 UUID，保证失败记录可按次追溯
     *
     * @param message 原始消息
     * @return 事件 ID
     */
    private String resolveEventId(Message message) {
        String messageId = message.getMessageProperties().getMessageId();
        String eventId = Objects.isNull(messageId) || messageId.isBlank()
                ? UUID.randomUUID().toString() : messageId;
        return trimAndTruncate(eventId, MAX_EVENT_ID_LENGTH);
    }
}
