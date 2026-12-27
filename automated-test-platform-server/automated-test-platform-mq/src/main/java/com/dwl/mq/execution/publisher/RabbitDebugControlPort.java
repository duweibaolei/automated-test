package com.dwl.mq.execution.publisher;

import com.dwl.common.enums.execution.DebugControlCommand;
import com.dwl.model.domain.execution.port.debug.DebugControlPort;
import com.dwl.mq.config.RabbitMqConfig;
import com.dwl.mq.execution.message.DebugControlMessage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Objects;

import static com.dwl.common.constant.mq.MqConstant.DEBUG_CONTROL_EXCHANGE;

/**
 * 基于 RabbitMQ 的调试控制指令投递实现
 * <p>
 * 实现领域层的 DebugControlPort，把控制指令发送到调试控制交换机，路由键为
 * debug.control.{nodeId}，由目标节点专属控制队列消费
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        基于 RabbitMQ 的调试控制指令投递实现
        
        实现领域层的 DebugControlPort，把控制指令发送到调试控制交换机，路由键为
        debug.control.{nodeId}，由目标节点专属控制队列消费
        """)
public class RabbitDebugControlPort implements DebugControlPort {

    /** 协作依赖：{@link RabbitTemplate} */
    private final RabbitTemplate rabbitTemplate;

    /**
     * 向指定节点投递调试控制指令
     *
     * @param sessionId   调试会话 ID
     * @param executionId 来源执行记录 ID
     * @param nodeId      执行节点 ID
     * @param command     控制指令
     */
    @Override
    public void send(Long sessionId, Long executionId, Long nodeId, DebugControlCommand command) {
        if (Objects.isNull(sessionId) || Objects.isNull(nodeId) || Objects.isNull(command)) {
            log.warn("调试控制指令缺少必要参数，已忽略：sessionId={}, nodeId={}, command={}",
                    sessionId, nodeId, command);
            return;
        }
        rabbitTemplate.convertAndSend(
                DEBUG_CONTROL_EXCHANGE,
                RabbitMqConfig.debugControlRoutingKey(nodeId),
                DebugControlMessage.builder()
                        .sessionId(sessionId)
                        .executionId(executionId)
                        .command(command.getCode())
                        .sentAt(LocalDateTime.now())
                        .build());
        log.info("调试控制指令已投递：sessionId={}, executionId={}, nodeId={}, command={}",
                sessionId, executionId, nodeId, command.getCode());
    }
}
