package com.dwl.model.domain.system.event;


import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.entity.UserRole;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户已创建事件
 * <p>
 * 当 User 聚合根通过工厂方法 create() 创建时发布，
 * 下游用于同步读模型、发送欢迎邮件、初始化用户偏好。
 *
 * @Author ByDWL
 */
@Getter
@ToString(callSuper = true)
@Schema(description = """
        用户已创建事件
        
        当 User 聚合根通过工厂方法 create() 创建时发布，
        下游用于同步读模型、发送欢迎邮件、初始化用户偏好。
        """)
public final class UserCreatedEvent extends UserEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 邮箱
     */
    @Schema(description = "邮箱")
    private final String email;

    /**
     * 角色 ID 集合
     */
    @Schema(description = "角色 ID 集合")
    private final List<Long> roleIds;

    /**
     * 构造函数
     *
     * @param user 用户聚合根
     */
    public UserCreatedEvent(User user) {
        super(user.getId(), user.getUsername());
        this.email = user.getEmail();
        this.roleIds = user.getRoles().stream()
                .map(UserRole::getRoleId)
                .collect(Collectors.toList());
    }

    /**
     * 反序列化构造函数
     *
     * @param eventId    事件唯一标识
     * @param occurredAt 事件发生时间
     * @param eventType  事件类型
     * @param userId     用户 ID
     * @param username   用户名
     * @param email      邮箱
     * @param roleIds    角色 ID 列表
     */
    @JsonCreator
    public UserCreatedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("occurredAt") LocalDateTime occurredAt,
            @JsonProperty("eventType") String eventType,
            @JsonProperty("userId") Long userId,
            @JsonProperty("username") String username,
            @JsonProperty("email") String email,
            @JsonProperty("roleIds") List<Long> roleIds) {
        super(eventId, occurredAt, eventType, userId, username);
        this.email = email;
        this.roleIds = roleIds;
    }
}
