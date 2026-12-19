package com.dwl.mq.domain.publisher;

import com.dwl.common.ddd.DomainEvent;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 待补发的领域事件
 * <p>
 * 保存发布失败事件的类型、标识、聚合根与原始载荷，供定时补发重新投递
 *
 * @param eventType   事件类型
 * @param eventId     事件唯一标识
 * @param aggregateId 聚合根标识
 * @param payload     事件载荷
 * @Author ByDWL
 */
@Schema(description = """
        待补发的领域事件
        
        保存发布失败事件的类型、标识、聚合根与原始载荷，供定时补发重新投递
        """)
public record PendingDomainEvent(String eventType, String eventId, String aggregateId, DomainEvent payload) {
}
