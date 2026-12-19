package com.dwl.common.ddd;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 领域事件发布器
 * <p>
 * 应用层在保存聚合根后调用本接口发布领域事件，由 MQ 异步投递给下游限界上下文
 *
 * @Author ByDWL
 */
@Schema(description = """
        领域事件发布器
        
        应用层在保存聚合根后调用本接口发布领域事件，由 MQ 异步投递给下游限界上下文
        """)
public interface DomainEventPublisher {

    /**
     * 发布实现 MQ 传输契约的领域事件
     *
     * @param event 领域事件
     */
    void publish(DomainEvent event);

}