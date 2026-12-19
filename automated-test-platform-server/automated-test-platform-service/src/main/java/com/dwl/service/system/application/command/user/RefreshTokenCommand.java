package com.dwl.service.system.application.command.user;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 刷新令牌请求
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@Schema(description = "刷新令牌请求")
public class RefreshTokenCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 旧访问令牌
     */
    @Schema(description = "旧访问令牌", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "旧令牌不能为空")
    private String oldToken;

    /**
     * 静态工厂方法
     *
     * @param oldToken 旧访问令牌
     * @return 刷新令牌请求
     */
    public static RefreshTokenCommand of(String oldToken) {
        RefreshTokenCommand command = new RefreshTokenCommand();
        command.setOldToken(oldToken);
        return command;
    }
}
