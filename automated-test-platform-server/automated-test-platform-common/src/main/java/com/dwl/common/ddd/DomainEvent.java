package com.dwl.common.ddd;

import com.dwl.common.util.StringUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DDD 领域事件基类
 * <p>
 * 领域事件含义是领域中有业务意义的事情，在聚合根的业务方法中产生，应用层在保存聚合根后发布，
 * 下游限界上下文进行异步消费。
 *
 * @Author ByDWL
 */
@Data
@ToString
@Schema(description = """
        DDD 领域事件基类
        
        领域事件含义是领域中有业务意义的事情，在聚合根的业务方法中产生，应用层在保存聚合根后发布，
        下游限界上下文进行异步消费。
        """)
public abstract class DomainEvent implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 事件的唯一标识
     */
    @Schema(description = "事件的唯一标识")
    private final String eventId;
    /**
     * 事件的发生时间
     */
    @Schema(description = "事件的发生时间")
    private final LocalDateTime occurredAt;
    /**
     * 时间类型（默认取类名）
     */
    @Schema(description = "时间类型（默认取类名）")
    private final String eventType;

    /**
     * 反序列化构造函数：由子事件类的 {@code @JsonCreator} 调用，还原消息头的元数据。
     * <p>
     * 事件类必须提供此构造入口，否则 MQ 消费者无法构造对应事件实例并会丢弃消息。
     *
     * @param eventId    事件唯一标识
     * @param occurredAt 事件的发生时间
     * @param eventType  事件类型，为空时按照当前类名回填
     */
    protected DomainEvent(String eventId, LocalDateTime occurredAt, String eventType) {
        this.eventId = eventId;
        this.occurredAt = occurredAt;
        this.eventType = StringUtils.isNullOrEmpty(eventType)
                ? this.getClass().getSimpleName() : eventType;
    }

    protected DomainEvent() {
        this.eventId = UUID.randomUUID().toString();
        this.eventType = this.getClass().getSimpleName();
        this.occurredAt = LocalDateTime.now();
    }

    /**
     * 聚合根标识（仅用于日志和追踪，不参与消息的序列化）
     * <p>
     * 默认返回 null，由具体事件按自身持有的聚合根 ID 覆写
     *
     * @return 聚合根 ID，未知时为 null
     */
    public String aggregateId() {
        return null;
    }

}
