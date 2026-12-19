package com.dwl.model.domain.execution.port.failure;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 执行结果受理失败记录端口
 * <p>
 * 由执行管控域声明、由 dao 模块实现；MQ 消费端只依赖本接口，不引用 service 与 dao。
 * 写入必须使用独立事务，不能与受理事务共用，避免受理回滚时记录一并丢失
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行结果受理失败记录端口
        
        由执行管控域声明、由 dao 模块实现；MQ 消费端只依赖本接口，不引用 service 与 dao。写入必须使用独立事务，不能与受理事务共用，避免受理回滚时记录一并丢失
        """)
public interface ExecutionResultFailurePort {

    /**
     * 记录一条结果受理失败
     *
     * @param executionId  执行记录 ID，可为空
     * @param eventId      消息事件 ID
     * @param errorClass   失败异常的类名
     * @param errorSummary 失败摘要
     * @param attempt      已投递次数
     */
    void record(Long executionId, String eventId, String errorClass, String errorSummary, int attempt);
}
