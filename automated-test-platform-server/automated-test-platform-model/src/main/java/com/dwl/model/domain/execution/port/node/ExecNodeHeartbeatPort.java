package com.dwl.model.domain.execution.port.node;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 执行节点心跳受理端口
 * <p>
 * 由 mq 层监听器调用，实现位于 service 层；mq 不直接依赖 service 或 dao
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行节点心跳受理端口
        
        由 mq 层监听器调用，实现位于 service 层；mq 不直接依赖 service 或 dao
        """)
public interface ExecNodeHeartbeatPort {

    /**
     * 受理一次节点心跳
     *
     * @param heartbeat 心跳数据
     */
    void accept(ExecNodeHeartbeatData heartbeat);
}
