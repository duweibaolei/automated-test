package com.dwl.mq.execution.publisher;

import com.dwl.model.domain.execution.port.debug.DebugSessionDispatchPort;
import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import com.dwl.mq.config.RabbitMqConfig;
import com.dwl.mq.execution.message.TaskExecuteMessage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.dwl.common.constant.mq.MqConstant.EXECUTION_EXCHANGE;

/**
 * 基于 RabbitMQ 的调试执行指令投递实现
 * <p>
 * 实现领域层的 DebugSessionDispatchPort，把调试执行指令发送到节点专属队列
 * atp.execution.task.execute.node.{nodeId}，与共享执行队列隔离，避免双投；
 * 消息携带 debugSessionId 供节点切换到逐步闸门执行
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        基于 RabbitMQ 的调试执行指令投递实现
        
        实现领域层的 DebugSessionDispatchPort，把调试执行指令发送到节点专属队列
        atp.execution.task.execute.node.{nodeId}，与共享执行队列隔离，避免双投；
        消息携带 debugSessionId 供节点切换到逐步闸门执行
        """)
public class RabbitDebugSessionDispatchPort implements DebugSessionDispatchPort {

    /** 协作依赖：{@link RabbitTemplate} */
    private final RabbitTemplate rabbitTemplate;

    /**
     * 投递单条调试执行指令
     *
     * @param command        执行指令
     * @param nodeId         执行节点 ID
     * @param debugSessionId 调试会话 ID
     */
    @Override
    public void dispatch(TaskExecutionCommand command, Long nodeId, Long debugSessionId) {
        if (Objects.isNull(command) || Objects.isNull(nodeId) || Objects.isNull(debugSessionId)) {
            log.warn("调试执行指令缺少必要参数，已忽略：nodeId={}, debugSessionId={}", nodeId, debugSessionId);
            return;
        }
        TaskExecuteMessage message = TaskExecuteMessage.from(command);
        message.setDebugSessionId(debugSessionId);
        rabbitTemplate.convertAndSend(
                EXECUTION_EXCHANGE,
                RabbitMqConfig.debugTaskExecuteRoutingKey(nodeId),
                message);
        log.info("调试执行指令已投递：taskId={}, executionId={}, nodeId={}, debugSessionId={}",
                command.taskId(), command.executionId(), nodeId, debugSessionId);
    }
}
