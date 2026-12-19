package com.dwl.service.system.application.vo.auth;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登陆 VO
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登陆 VO")
public class LoginVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 访问令牌
     */
    @Schema(description = "访问令牌")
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
     * 用户 ID
     */
    @Schema(description = "用户 ID")
    private String userId;

    /**
     * 用户名称
     */
    @Schema(description = "用户名称")
    private String username;

    /**
     * 昵称
     */
    @Schema(description = "昵称")
    private String nickname;
}
