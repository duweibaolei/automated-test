package com.dwl.model.domain.system.event;


import com.dwl.common.enums.EnableStatus;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 用户状态已变更事件
 * <p>
 * 当 User 聚合根调用 enable()、disable() 或 changeStatus() 且状态实际发生变化时发布，
 * 下游可用于禁用用户时使其会话失效、同步读模型状态。
 *
 * @Author ByDWL
 */
@Getter
@ToString(callSuper = true)
@Schema(description = """
        用户状态已变更事件
        
        当 User 聚合根调用 enable()、disable() 或 changeStatus() 且状态实际发生变化时发布，
        下游可用于禁用用户时使其会话失效、同步读模型状态。
        """)
public final class UserStatusChangedEvent extends UserEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 旧状态
     */
    @Schema(description = "旧状态")
    private final Integer oldStatus;

    /**
     * 新状态
     */
    @Schema(description = "新状态")
    private final Integer newStatus;

    /**
     * 构造函数
     *
     * @param userId    用户 ID
     * @param username  用户名称
     * @param oldStatus 旧状态
     * @param newStatus 新状态
     */
    public UserStatusChangedEvent(Long userId, String username,
                                  Integer oldStatus, Integer newStatus) {
        super(userId, username);
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
    }

    /**
     * 反序列化构造函数
     *
     * @param eventId    事件唯一标识
     * @param occurredAt 事件发生时间
     * @param eventType  事件类型
     * @param userId     用户 ID
     * @param username   用户名称
     * @param oldStatus  旧状态
     * @param newStatus  新状态
     */
    @JsonCreator
    public UserStatusChangedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("occurredAt") LocalDateTime occurredAt,
            @JsonProperty("eventType") String eventType,
            @JsonProperty("userId") Long userId,
            @JsonProperty("username") String username,
            @JsonProperty("oldStatus") Integer oldStatus,
            @JsonProperty("newStatus") Integer newStatus) {
        super(eventId, occurredAt, eventType, userId, username);
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
    }

    /**
     * 是否为禁用操作
     *
     * @return 是否为禁用
     */
    public boolean isDisabling() {
        return EnableStatus.isDisabled(newStatus);
    }

    /**
     * 是否为启用操作
     *
     * @return 是否为启用
     */
    public boolean isEnabling() {
        return EnableStatus.isEnabled(newStatus);
    }
}
