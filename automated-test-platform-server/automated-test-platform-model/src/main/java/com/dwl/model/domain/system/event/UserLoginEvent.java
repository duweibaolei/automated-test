package com.dwl.model.domain.system.event;


import com.dwl.model.domain.system.aggregate.User;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 用户已登录事件
 * <p>
 * 当 User 聚合根通过业务方法 login() 登录成功后产生，
 * 下游可用于记录登录审计、统计在线用户等。
 *
 * @Author ByDWL
 */
@EqualsAndHashCode(callSuper = true)
@Data
@ToString(callSuper = true)
@Schema(description = """
        用户已登录事件
        
        当 User 聚合根通过业务方法 login() 登录成功后产生，
        下游可用于记录登录审计、统计在线用户等。
        """)
public final class UserLoginEvent extends UserEvent {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 昵称
     */
    @Schema(description = "昵称",
            example = "管理员")
    private final String nickname;
    /**
     * 访问令牌
     */
    @Schema(description = "访问令牌")
    @ToString.Exclude
    private String token;
    /**
     * 令牌类型
     */
    @Schema(description = "令牌类型",
            example = "Bearer")
    private String tokenType;
    /**
     * 过期时间（秒）
     */
    @Schema(description = "过期时间（秒）",
            example = "86400")
    private Long expiresIn;

    /**
     * 构造函数
     *
     * @param user 完成登录的用户聚合根
     */
    public UserLoginEvent(User user) {
        super(user.getId(), user.getUsername());
        this.nickname = user.getRealName();
    }

    /**
     * 反序列化构造函数
     * <p>
     * MQ 消费方按 JSON 还原事件，令牌字段由发布方在应用层回填后一并序列化。
     *
     * @param eventId    事件唯一标识
     * @param occurredAt 事件发生时间
     * @param eventType  事件类型
     * @param token      访问令牌
     * @param tokenType  令牌类型
     * @param expiresIn  过期时间（秒）
     * @param userId     用户 ID
     * @param username   用户名
     * @param nickname   昵称
     */
    @JsonCreator
    public UserLoginEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("occurredAt") LocalDateTime occurredAt,
            @JsonProperty("eventType") String eventType,
            @JsonProperty("token") String token,
            @JsonProperty("tokenType") String tokenType,
            @JsonProperty("expiresIn") Long expiresIn,
            @JsonProperty("userId") Long userId,
            @JsonProperty("username") String username,
            @JsonProperty("nickname") String nickname) {
        super(eventId, occurredAt, eventType, userId, username);
        this.token = token;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
        this.nickname = nickname;
    }
}
