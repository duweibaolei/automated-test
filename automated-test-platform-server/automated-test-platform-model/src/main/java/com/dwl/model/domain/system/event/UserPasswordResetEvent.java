package com.dwl.model.domain.system.event;


import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 用户密码已重置事件
 * <p>
 * 当 User 聚合根调用 resetPassword() 重置密码时产生，
 * 下游可用于强制该用户已登录会话失效、记录密码变更审计。
 *
 * @Author ByDWL
 */
@ToString(callSuper = true)
@Schema(description = """
        用户密码已重置事件
        
        当 User 聚合根调用 resetPassword() 重置密码时产生，
        下游可用于强制该用户已登录会话失效、记录密码变更审计。
        """)
public final class UserPasswordResetEvent extends UserEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 构造函数
     *
     * @param userId   用户 ID
     * @param username 用户名
     */
    public UserPasswordResetEvent(Long userId, String username) {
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
    public UserPasswordResetEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("occurredAt") LocalDateTime occurredAt,
            @JsonProperty("eventType") String eventType,
            @JsonProperty("userId") Long userId,
            @JsonProperty("username") String username) {
        super(eventId, occurredAt, eventType, userId, username);
    }
}
