package com.dwl.model.domain.execution.port.task;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 任务执行指令投递端口
 * <p>
 * 由执行管控域声明，由 MQ 模块实现；领域与业务层只依赖本接口，不直接引用 RabbitMQ
 *
 * @Author ByDWL
 */
@Schema(description = """
        任务执行指令投递端口
        
        由执行管控域声明，由 MQ 模块实现；领域与业务层只依赖本接口，不直接引用 RabbitMQ
        """)
public interface TaskExecutionDispatchPort {

    /**
     * 投递单条执行指令
     *
     * @param command 执行指令
     */
    void dispatch(TaskExecutionCommand command);

    /**
     * 延迟投递单条执行指令
     * <p>
     * 用于失败重试退避：消息先进入延迟队列，到期后由死信路由回到执行指令队列
     *
     * @param command 执行指令
     * @param delayMs 延迟毫秒数
     */
    void dispatchDelayed(TaskExecutionCommand command, long delayMs);

    /**
     * 投递取消指令
     * <p>
     * 取消已下发到节点的执行记录：节点收到后终止本地执行，避免任务已取消但执行记录仍回传通过
     *
     * @param taskId      任务 ID
     * @param executionId 执行记录 ID
     * @param nodeName    节点名称，作为节点专属取消队列的路由键后缀
     * @param reason      取消原因，仅用于节点日志
     */
    void cancel(Long taskId, Long executionId, String nodeName, String reason);

    /**
     * 上报重试次数已耗尽
     * <p>
     * 消息进入执行域死信队列，便于人工排查；执行记录本身保持失败状态
     *
     * @param taskId      任务 ID
     * @param executionId 执行记录 ID
     * @param retryIndex  已耗尽的重试序号
     */
    void reportRetryExhausted(Long taskId, Long executionId, Integer retryIndex);
}
