package com.dwl.common.ddd;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * DDD 聚合根基类
 * <p>
 * 聚合根是聚合的入口，外部对象只能引用聚合根，不能直接引用聚合内的实体，聚合根是维护聚合内的
 * 业务规则一致性，是事物的边界，一个事务只能修改一个聚合根。
 *
 * @Author ByDWL
 */
@SuperBuilder
@NoArgsConstructor
@Schema(description = """
        DDD 聚合根基类
        
        聚合根是聚合的入口，外部对象只能引用聚合根，不能直接引用聚合内的实体，聚合根是维护聚合内的
        业务规则一致性，是事物的边界，一个事务只能修改一个聚合根。
        """)
public abstract class AggregateRoot<ID extends Serializable> extends Entity<ID> {
    @Serial
    private static final long serialVersionUID = 1L;


    /**
     * 聚合根产生的领域事件列表
     */
    @Schema(description = "聚合根产生的领域事件列表")
    private final transient List<DomainEvent> domainEventList = new ArrayList<>();

    /**
     * 注册领域事件（由聚合根的业务方法进行调用）
     *
     * @param event 领域事件
     */
    protected void registerEvent(DomainEvent event) {
        if (Objects.nonNull(event)) {
            domainEventList.add(event);
        }
    }

    /**
     * 按类型取出领域事件并清空（消费）
     * <p>
     * 适用于应用层只关心某一类（比如创建用户时的 UserCreatedEvent）时，只取走
     * 指定类型，避免误发布同聚合根的其他事件。
     *
     * @param eventType 事件类型
     * @param <E>       领域事件类型
     * @return 指定类型的领域事件不可变列表
     */
    public <E extends DomainEvent> List<E> pullDomainEventList(Class<E> eventType) {
        List<E> events = this.domainEventList.stream()
                .filter(eventType::isInstance)
                .map(eventType::cast)
                .toList();
        this.domainEventList.removeIf(eventType::isInstance);
        return events;
    }

}
