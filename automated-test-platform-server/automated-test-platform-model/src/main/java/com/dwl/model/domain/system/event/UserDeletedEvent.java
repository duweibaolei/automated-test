package com.dwl.model.domain.system.event;


import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 用户已删除事件
 * <p>
 * 当 User 聚合根调用 delete() 逻辑删除时发布，
 * 下游用于清理读模型、清理关联数据、注销第三方账号等操作。
 *
 * @Author ByDWL
 */
@ToString(callSuper = true)
@Schema(description = """
        用户已删除事件
        
        当 User 聚合根调用 delete() 逻辑删除时发布，
        下游用于清理读模型、清理关联数据、注销第三方账号等操作。
        """)
public final class UserDeletedEvent extends UserEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 构造函数
     *
     * @param userId   用户 ID
     * @param username 用户名称
     */
    public UserDeletedEvent(Long userId, String username) {
        super(userId, username);
    }

    /**
     * 反序列化构造函数
     *
     * @param eventId    事件唯一标识
     * @param occurredAt 事件发生时间
     * @param eventType  事件类型
     * @param userId     用户 ID
     * @param username   用户名称
     */
    @JsonCreator
    public UserDeletedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("occurredAt") LocalDateTime occurredAt,
            @JsonProperty("eventType") String eventType,
            @JsonProperty("userId") Long userId,
            @JsonProperty("username") String username) {
        super(eventId, occurredAt, eventType, userId, username);
    }
}
