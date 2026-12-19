package com.dwl.model.domain.execution.port.debug;

import com.dwl.model.domain.execution.port.task.TaskExecutionCommand;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 调试执行指令投递端口
 * <p>
 * 由执行管控域声明，由 MQ 模块实现；把调试会话的执行指令投递到节点专属队列，
 * 与普通执行共享队列隔离，避免同一指令被普通节点与调试节点双投
 *
 * @Author ByDWL
 */
@Schema(description = """
        调试执行指令投递端口
        
        由执行管控域声明，由 MQ 模块实现；把调试会话的执行指令投递到节点专属队列，
        与普通执行共享队列隔离，避免同一指令被普通节点与调试节点双投
        """)
public interface DebugSessionDispatchPort {

    /**
     * 投递单条调试执行指令
     *
     * @param command        执行指令
     * @param nodeId         执行节点 ID
     * @param debugSessionId 调试会话 ID
     */
    void dispatch(TaskExecutionCommand command, Long nodeId, Long debugSessionId);
}
