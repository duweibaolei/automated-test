package com.dwl.model.domain.execution.port.result;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 执行结果受理端口
 * <p>
 * 由执行管控域声明，由 service 模块实现；MQ 消费者只依赖本接口，
 * 不引用 service 与 dao
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行结果受理端口
        
        由执行管控域声明，由 service 模块实现；MQ 消费者只依赖本接口，
        不引用 service 与 dao
        """)
public interface ExecutionResultPort {

    /**
     * 受理一条执行结果
     * <p>
     * 实现方按「执行记录 ID + 当前状态」做幂等判断，重复投递直接跳过，不抛异常
     *
     * @param result 执行结果数据
     */
    void accept(ExecutionResultData result);
}
