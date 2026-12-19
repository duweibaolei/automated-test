package com.dwl.model.domain.execution.port.debug;

import com.dwl.common.enums.execution.DebugControlCommand;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单步调试控制指令投递端口
 * <p>
 * 由执行管控域声明，由 MQ 模块实现；领域与业务层只依赖本接口，不直接引用 RabbitMQ
 *
 * @Author ByDWL
 */
@Schema(description = """
        单步调试控制指令投递端口
        
        由执行管控域声明，由 MQ 模块实现；领域与业务层只依赖本接口，不直接引用 RabbitMQ
        """)
public interface DebugControlPort {

    /**
     * 向指定节点投递调试控制指令
     *
     * @param sessionId   调试会话 ID
     * @param executionId 来源执行记录 ID
     * @param nodeId      执行节点 ID
     * @param command     控制指令
     */
    void send(Long sessionId, Long executionId, Long nodeId, DebugControlCommand command);
}
