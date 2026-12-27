package com.dwl.mq.execution.publisher;

import com.dwl.common.enums.execution.runtime.ExecNodeRuntimeField;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.model.domain.execution.port.task.TaskExecutionDispatchPort;
import com.dwl.mq.config.RabbitMqConfig;
import com.dwl.mq.execution.message.TaskCancelMessage;
import com.dwl.mq.execution.message.TaskExecuteMessage;
import com.dwl.mq.support.MqTransactionSupport;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.dwl.common.constant.mq.MqConstant.*;

/**
 * 基于 RabbitMQ 的任务执行指令投递实现
 * <p>
 * 实现领域层的 TaskExecutionDispatchPort，将执行指令发送到执行集成交换机；
 * 事务内调用时延迟到提交后发送，事务回滚不会留下已投递的孤儿指令；
 * 提交后发送失败只记录错误，执行记录由 running 超时回收扫描器兜底收敛。
 * 延迟发送把指令投到重试延迟队列，到期后经死信路由回到执行指令队列；
 * 重试耗尽时向执行域死信交换机发送一条通告消息；任务取消时向执行节点的专属队列投递取消指令
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        基于 RabbitMQ 的任务执行指令投递实现
        
        实现领域层的 TaskExecutionDispatchPort，将执行指令发送到执行集成交换机；
        事务内调用时延迟到提交后发送，事务回滚不会留下已投递的孤儿指令；
        提交后发送失败只记录错误，执行记录由 running 超时回收扫描器兜底收敛。
        延迟发送把指令投到重试延迟队列，到期后经死信路由回到执行指令队列；
        重试耗尽时向执行域死信交换机发送一条通告消息
        """)
public class RabbitTaskExecutionDispatchPort implements TaskExecutionDispatchPort {

    /** 协作依赖：{@link RabbitTemplate} */
    private final RabbitTemplate rabbitTemplate;

    /**
     * 投递单条执行指令
     * <p>
     * 事务内调用延迟到提交后发送：若事务回滚，指令不会留在队列里被节点执行，
     * 避免补派发再次派发同一条执行记录造成重复执行
     *
     * @param command 执行指令
     */
    @Override
    public void dispatch(TaskExecutionCommand command) {
        TaskExecuteMessage message = TaskExecuteMessage.from(command);
        afterCommit(() -> {
            rabbitTemplate.convertAndSend(
                    EXECUTION_EXCHANGE,
                    EXECUTION_COMMAND_TASK_EXECUTE_ROUTING_KEY,
                    message);
            log.info("任务执行指令已投递：taskId={}，executionId={}，caseId={}",
                    command.taskId(), command.executionId(), command.caseId());
        }, "任务执行指令投递失败，等待超时回收兜底", command.taskId(), command.executionId());
    }

    /**
     * 延迟投递单条执行指令
     *
     * @param command 执行指令
     * @param delayMs 延迟毫秒数
     */
    @Override
    public void dispatchDelayed(TaskExecutionCommand command, long delayMs) {
        long delay = Math.max(0L, delayMs);
        TaskExecuteMessage message = TaskExecuteMessage.from(command);
        // 按 TTL 分级队列投递，队列级 TTL 与消息延迟同档，避免不同延迟互相阻塞
        afterCommit(() -> {
            rabbitTemplate.convertAndSend("", RabbitMqConfig.retryDelayQueueName(delay), message);
            log.info("任务执行指令延迟投递：taskId={}，executionId={}，retryIndex={}，delayMs={}",
                    command.taskId(), command.executionId(), command.retryIndex(), delay);
        }, "任务执行指令延迟投递失败", command.taskId(), command.executionId());
    }

    /**
     * 投递取消指令
     * <p>
     * 取消指令只发给执行该记录的节点，节点按 executionId 终止本地执行；
     * 事务内调用同样延迟到提交后发送，避免任务取消回滚后仍通知节点终止
     *
     * @param taskId      任务 ID
     * @param executionId 执行记录 ID
     * @param nodeName    节点名称，作为节点专属取消队列的路由键后缀
     * @param reason      取消原因，仅用于节点日志
     */
    @Override
    public void cancel(Long taskId, Long executionId, String nodeName, String reason) {
        TaskCancelMessage message = TaskCancelMessage.of(taskId, executionId, reason);
        afterCommit(() -> {
            rabbitTemplate.convertAndSend(EXECUTION_EXCHANGE,
                    EXECUTION_COMMAND_TASK_CANCEL_ROUTING_KEY_PREFIX + nodeName, message);
            log.info("任务取消指令已投递：taskId={}，executionId={}，nodeName={}",
                    taskId, executionId, nodeName);
        }, "任务取消指令投递失败", taskId, executionId);
    }

    /**
     * 上报重试次数已耗尽
     * <p>
     * 消息进入执行域死信队列，便于人工排查；执行记录本身保持失败状态
     *
     * @param taskId      任务 ID
     * @param executionId 执行记录 ID
     * @param retryIndex  已耗尽的重试序号
     */
    @Override
    public void reportRetryExhausted(Long taskId, Long executionId, Integer retryIndex) {
        Map<String, Object> notice = new LinkedHashMap<>();
        notice.put("taskId", taskId);
        notice.put("executionId", executionId);
        notice.put("retryIndex", retryIndex);
        notice.put(ExecNodeRuntimeField.REPORTED_AT.getCode(), LocalDateTime.now().toString());
        rabbitTemplate.convertAndSend(EXECUTION_DLX_EXCHANGE,
                EXECUTION_RETRY_EXHAUSTED_ROUTING_KEY, notice);
        log.warn("任务执行重试次数已耗尽：taskId={}，executionId={}，retryIndex={}",
                taskId, executionId, retryIndex);
    }

    /**
     * 事务提交后发送，无事务时立即发送
     * <p>
     * 事务时机统一走 {@link MqTransactionSupport}，与领域事件共用同一套实现；
     * 提交后发送失败不向调用方抛出：事务已提交，抛出只会让上游误判业务失败，
     * 只记录错误并由 running 超时回收扫描器收敛执行记录
     *
     * @param action         实际发送动作
     * @param failureMessage 发送失败的日志说明
     * @param taskId         任务 ID，用于失败日志定位
     * @param executionId    执行记录 ID，用于失败日志定位
     */
    private void afterCommit(Runnable action, String failureMessage, Long taskId, Long executionId) {
        MqTransactionSupport.afterCommit(() -> sendQuietly(action, failureMessage, taskId, executionId));
    }

    /**
     * 执行发送并吞掉发送异常
     *
     * @param action         实际发送动作
     * @param failureMessage 发送失败的日志说明
     * @param taskId         任务 ID，用于失败日志定位
     * @param executionId    执行记录 ID，用于失败日志定位
     */
    private void sendQuietly(Runnable action, String failureMessage, Long taskId, Long executionId) {
        try {
            action.run();
        } catch (Exception e) {
            log.error("{}：taskId={}，executionId={}", failureMessage, taskId, executionId, e);
        }
    }
}
