package com.dwl.model.domain.system.event;


import com.dwl.common.ddd.DomainEvent;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 用户领域事件基类
 * <p>
 * 统一承载用户事件的公共字段（用户 ID、用户名称）与聚合根标识映射，
 * 子类只需补充自身业务字段，并提供业务构造与 @JsonCreator 反序列化构造。
 * 事件层级已密封（sealed），新增事件类型需在 permits 中显式登记。
 *
 * @Author ByDWL
 */
@Getter
@ToString(callSuper = true)
@Schema(description = """
        用户领域事件基类
        
        统一承载用户事件的公共字段（用户 ID、用户名称）与聚合根标识映射，
        子类只需补充自身业务字段，并提供业务构造与 @JsonCreator 反序列化构造。
        事件层级已密封（sealed），新增事件类型需在 permits 中显式登记。
        """)
public abstract sealed class UserEvent extends DomainEvent
        permits UserCreatedEvent, UserDeletedEvent, UserLoginEvent,
        UserPasswordResetEvent, UserProfileUpdatedEvent, UserStatusChangedEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户 ID
     */
    @Schema(description = "用户 ID",
            example = "1")
    private final Long userId;

    /**
     * 用户名称
     */
    @Schema(description = "用户名称",
            example = "admin")
    private final String username;

    /**
     * 业务构造函数：由聚合根的业务方法调用
     *
     * @param userId   用户 ID
     * @param username 用户名称
     */
    protected UserEvent(Long userId, String username) {
        super();
        this.userId = userId;
        this.username = username;
    }

    /**
     * 反序列化构造函数：由子事件类的 {@code @JsonCreator} 调用
     *
     * @param eventId    事件唯一标识
     * @param occurredAt 事件发生时间
     * @param eventType  事件类型，为空时按照当前类名回填
     * @param userId     用户 ID
     * @param username   用户名称
     */
    protected UserEvent(String eventId, LocalDateTime occurredAt, String eventType,
                        Long userId, String username) {
        super(eventId, occurredAt, eventType);
        this.userId = userId;
        this.username = username;
    }

    /**
     * 聚合根标识
     *
     * @return 用户 ID 字符串
     */
    @Override
    public String aggregateId() {
        return Objects.isNull(userId) ? null : String.valueOf(userId);
    }
}
