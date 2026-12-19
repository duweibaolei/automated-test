package com.dwl.model.domain.execution.port.debug;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单步调试结果受理端口
 * <p>
 * 由执行管控域声明，由 service 模块实现；MQ 消费者只依赖本接口，不引用 service 与 dao
 *
 * @Author ByDWL
 */
@Schema(description = """
        单步调试结果受理端口
        
        由执行管控域声明，由 service 模块实现；MQ 消费者只依赖本接口，不引用 service 与 dao
        """)
public interface DebugStepResultPort {

    /**
     * 受理一条单步调试结果
     * <p>
     * 会话不存在时只记录日志，不抛异常，避免阻塞消息确认
     *
     * @param data 调试结果数据
     */
    void accept(DebugStepResultData data);
}
