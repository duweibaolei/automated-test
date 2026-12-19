package com.dwl.mq.execution.publisher;

import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.mq.execution.message.TaskCancelMessage;
import com.dwl.mq.execution.message.TaskExecuteMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;

import static com.dwl.common.constant.mq.MqConstant.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 执行指令投递时机测试
 * <p>
 * 覆盖事务提交后发送、事务回滚不发送、无事务立即发送，以及提交后发送失败不向调用方抛出
 *
 * @Author ByDWL
 */
class RabbitTaskExecutionDispatchPortTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    private final RabbitTaskExecutionDispatchPort port =
            new RabbitTaskExecutionDispatchPort(rabbitTemplate);

    /**
     * 每个用例结束后清理事务同步状态
     */
    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    /**
     * 事务内调用应先登记同步，提交后才真正投递
     */
    @Test
    void shouldSendOnlyAfterCommitInsideTransaction() {
        TransactionSynchronizationManager.initSynchronization();

        port.dispatch(command());

        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));

        syncCallbacks().forEach(TransactionSynchronization::afterCommit);

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(EXECUTION_EXCHANGE), eq(EXECUTION_COMMAND_TASK_EXECUTE_ROUTING_KEY),
                any(TaskExecuteMessage.class));
    }

    /**
     * 事务回滚（未执行 afterCommit）时不得投递孤儿指令
     */
    @Test
    void shouldNotSendWhenTransactionRollsBack() {
        TransactionSynchronizationManager.initSynchronization();

        port.dispatch(command());

        TransactionSynchronizationManager.clearSynchronization();

        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    /**
     * 无事务时立即投递
     */
    @Test
    void shouldSendImmediatelyWithoutTransaction() {
        port.dispatch(command());

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(EXECUTION_EXCHANGE), eq(EXECUTION_COMMAND_TASK_EXECUTE_ROUTING_KEY),
                any(TaskExecuteMessage.class));
    }

    /**
     * 提交后发送失败只记录错误，不向调用方抛出
     */
    @Test
    void shouldSwallowSendFailureAfterCommit() {
        doThrow(new AmqpException("MQ 不可用"))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        TransactionSynchronizationManager.initSynchronization();

        port.dispatch(command());

        assertThatCode(() -> syncCallbacks().forEach(TransactionSynchronization::afterCommit))
                .doesNotThrowAnyException();
    }

    /**
     * 事务内投递取消指令：提交后才发送到节点专属取消路由键
     */
    @Test
    void shouldSendCancelAfterCommitInsideTransaction() {
        TransactionSynchronizationManager.initSynchronization();

        port.cancel(1L, 100L, "node-01", "任务已取消");

        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));

        syncCallbacks().forEach(TransactionSynchronization::afterCommit);

        TaskCancelMessage payload = capturedCancelPayload();
        assertThat(payload.getTaskId()).isEqualTo("1");
        assertThat(payload.getExecutionId()).isEqualTo("100");
        assertThat(payload.getReason()).isEqualTo("任务已取消");
        assertThat(payload.getRequestedAt()).isNotNull();
    }

    /**
     * 无事务时立即投递取消指令
     */
    @Test
    void shouldSendCancelImmediatelyWithoutTransaction() {
        port.cancel(1L, 100L, "node-01", "任务已取消");

        TaskCancelMessage payload = capturedCancelPayload();
        assertThat(payload.getExecutionId()).isEqualTo("100");
    }

    /**
     * 19 位雪花 ID 必须以字符串序列化，避免节点按数值解析后丢精度匹配失败
     *
     * @throws Exception 序列化异常
     */
    @Test
    void shouldSerializeSnowflakeExecutionIdAsString() throws Exception {
        long executionId = 2133620277064216578L;

        port.cancel(2133620277064216578L, executionId, "node-01", "任务已取消");

        TaskCancelMessage payload = capturedCancelPayload();
        assertThat(payload.getExecutionId()).isEqualTo("2133620277064216578");
        assertThat(JsonUtils.lenientMapper().writeValueAsString(payload))
                .contains("\"executionId\":\"2133620277064216578\"");
    }

    /**
     * 取消指令发送失败只记录错误，不向调用方抛出
     */
    @Test
    void shouldSwallowCancelSendFailure() {
        doThrow(new AmqpException("MQ 不可用"))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        TransactionSynchronizationManager.initSynchronization();

        port.cancel(1L, 100L, "node-01", "任务已取消");

        assertThatCode(() -> syncCallbacks().forEach(TransactionSynchronization::afterCommit))
                .doesNotThrowAnyException();
    }

    /**
     * 读取取消指令的投递参数
     *
     * @return 取消指令负载
     */
    private TaskCancelMessage capturedCancelPayload() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(EXECUTION_EXCHANGE),
                eq(EXECUTION_COMMAND_TASK_CANCEL_ROUTING_KEY_PREFIX + "node-01"),
                captor.capture());
        return (TaskCancelMessage) captor.getValue();
    }

    /**
     * 读取已登记的事务同步回调
     *
     * @return 同步回调列表
     */
    private List<TransactionSynchronization> syncCallbacks() {
        return TransactionSynchronizationManager.getSynchronizations();
    }

    /**
     * 构造最小执行指令
     *
     * @return 执行指令
     */
    private TaskExecutionCommand command() {
        return new TaskExecutionCommand(1L, 100L, 10L, "CASE-0001", "登录用例", 5L,
                "chromium", 0, List.of(), 2, "dev", "开发环境", "http://localhost",
                List.of(), null, null, null, Map.of(), List.of());
    }
}
