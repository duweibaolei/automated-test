package com.dwl.service.system.application.command.user;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 退出登录请求
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@Schema(description = "退出登录请求")
public class LogoutCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 当前访问令牌
     */
    @Schema(description = "当前访问令牌", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "令牌不能为空")
    private String token;

    /**
     * 静态工厂方法
     *
     * @param token 当前访问令牌
     * @return 退出登录请求
     */
    public static LogoutCommand of(String token) {
        LogoutCommand command = new LogoutCommand();
        command.setToken(token);
        return command;
    }
}
