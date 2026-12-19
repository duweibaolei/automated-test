package com.dwl.mq.execution.consumer;

import com.dwl.model.domain.execution.port.debug.DebugStepResultPort;
import com.dwl.model.domain.execution.port.result.ExecutionResultData;
import com.dwl.model.domain.execution.port.result.ExecutionResultPort;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureClassifier.FailureType;
import com.dwl.mq.execution.consumer.result.ExecutionResultFailureRecorder;
import com.dwl.mq.execution.consumer.result.ExecutionResultRetryPublisher;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.dao.QueryTimeoutException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static com.dwl.common.constant.mq.MqConstant.EXECUTION_RESULT_RETRY_COUNT_HEADER;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 执行结果消息监听器测试
 * <p>
 * 覆盖 TD-192：正常受理确认、可恢复异常按退避重投、重试耗尽进入死信、不可恢复异常直接进入死信、
 * 毒消息与缺失执行记录 ID 不重试；重投与失败记录都在受理事务之外执行
 *
 * @Author ByDWL
 */
class ExecutionResultListenerTest {

    private static final long DELIVERY_TAG = 7L;

    private static final String NORMAL_BODY = "{\"executionId\":100,\"status\":\"passed\"}";

    private final ExecutionResultPort executionResultPort = mock(ExecutionResultPort.class);

    private final DebugStepResultPort debugStepResultPort = mock(DebugStepResultPort.class);

    private final ExecutionResultRetryPublisher retryPublisher = mock(ExecutionResultRetryPublisher.class);

    private final ExecutionResultFailureRecorder failureRecorder = mock(ExecutionResultFailureRecorder.class);

    private final ExecutionResultListener listener = new ExecutionResultListener(
            executionResultPort, debugStepResultPort, new ExecutionResultFailureClassifier(),
            retryPublisher, failureRecorder);

    @BeforeEach
    void setUp() {
        when(retryPublisher.republishForRetry(any(Message.class), anyInt())).thenReturn(true);
    }

    @Test
    @DisplayName("正常结果应受理并确认消息")
    void shouldAcceptAndAckNormalResult() throws IOException {
        Channel channel = mock(Channel.class);

        listener.onMessage(message(NORMAL_BODY, null), channel);

        verify(executionResultPort).accept(any(ExecutionResultData.class));
        verify(channel).basicAck(DELIVERY_TAG, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
        verify(retryPublisher, never()).republishForRetry(any(Message.class), anyInt());
    }

    @Test
    @DisplayName("可恢复异常在重试预算内重投并确认原消息")
    void shouldRepublishWhenTransientFailure() throws IOException {
        Channel channel = mock(Channel.class);
        doThrow(new QueryTimeoutException("查询超时"))
                .when(executionResultPort).accept(any(ExecutionResultData.class));

        listener.onMessage(message(NORMAL_BODY, null), channel);

        verify(retryPublisher).republishForRetry(any(Message.class), eq(1));
        verify(channel).basicAck(DELIVERY_TAG, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
        verify(failureRecorder, never()).record(any(), any(), any(), any(), anyInt());
    }

    @Test
    @DisplayName("重试消息头递增投递序号")
    void shouldIncreaseAttemptFromHeader() throws IOException {
        Channel channel = mock(Channel.class);
        doThrow(new QueryTimeoutException("查询超时"))
                .when(executionResultPort).accept(any(ExecutionResultData.class));

        listener.onMessage(message(NORMAL_BODY, 2), channel);

        verify(retryPublisher).republishForRetry(any(Message.class), eq(3));
    }

    @Test
    @DisplayName("重试耗尽后进入死信并记录瞬时失败")
    void shouldDeadLetterWhenRetryExhausted() throws IOException {
        Channel channel = mock(Channel.class);
        when(retryPublisher.republishForRetry(any(Message.class), anyInt())).thenReturn(false);
        doThrow(new QueryTimeoutException("查询超时"))
                .when(executionResultPort).accept(any(ExecutionResultData.class));

        listener.onMessage(message(NORMAL_BODY, null), channel);

        verify(channel).basicNack(eq(DELIVERY_TAG), eq(false), eq(false));
        verify(failureRecorder).record(eq(FailureType.TRANSIENT_EXHAUSTED), eq(100L), any(), any(), eq(1));
    }

    @Test
    @DisplayName("未知异常不重试，直接进入死信并记为未知失败")
    void shouldDeadLetterWithoutRetryForUnknownException() throws IOException {
        Channel channel = mock(Channel.class);
        doThrow(new IllegalStateException("空指针"))
                .when(executionResultPort).accept(any(ExecutionResultData.class));

        listener.onMessage(message(NORMAL_BODY, null), channel);

        verify(retryPublisher, never()).republishForRetry(any(Message.class), anyInt());
        verify(channel).basicNack(eq(DELIVERY_TAG), eq(false), eq(false));
        verify(failureRecorder).record(eq(FailureType.UNKNOWN), eq(100L), any(), any(), eq(1));
    }

    @Test
    @DisplayName("反序列化失败按毒消息直接进入死信，不重试")
    void shouldDeadLetterWhenBodyIsNotJson() throws IOException {
        Channel channel = mock(Channel.class);

        listener.onMessage(message("不是合法 JSON", null), channel);

        verify(channel).basicNack(eq(DELIVERY_TAG), eq(false), eq(false));
        verify(executionResultPort, never()).accept(any());
        verify(retryPublisher, never()).republishForRetry(any(Message.class), anyInt());
        verify(failureRecorder).record(eq(FailureType.POISON), isNull(), any(), any(), eq(1));
    }

    @Test
    @DisplayName("缺少执行记录 ID 直接进入死信，不重试")
    void shouldDeadLetterWhenExecutionIdMissing() throws IOException {
        Channel channel = mock(Channel.class);

        listener.onMessage(message("{\"status\":\"passed\"}", null), channel);

        verify(executionResultPort, never()).accept(any());
        verify(retryPublisher, never()).republishForRetry(any(Message.class), anyInt());
        verify(channel).basicNack(eq(DELIVERY_TAG), eq(false), eq(false));
        verify(failureRecorder).record(eq(FailureType.UNROUTABLE), isNull(), any(), isNull(), eq(1));
    }

    /**
     * 构造消息
     *
     * @param body        消息体
     * @param retryHeader 已投递次数消息头，为空表示首投
     * @return 消息
     */
    private Message message(String body, Integer retryHeader) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(DELIVERY_TAG);
        properties.setMessageId("event-1");
        if (retryHeader != null) {
            properties.setHeader(EXECUTION_RESULT_RETRY_COUNT_HEADER, retryHeader);
        }
        return new Message(body.getBytes(StandardCharsets.UTF_8), properties);
    }
}
