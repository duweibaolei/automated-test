package com.dwl.service.system.application.command.user;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 重置密码命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "重置密码命令")
public class ResetPasswordCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户 ID
     */
    @NotNull(message = "用户 ID 不能为空")
    @Schema(description = "用户 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long userId;

    /**
     * 新密码 (明文，Handler 内加密)
     */
    @NotBlank(message = "新密码不能为空")
    @Schema(description = "新密码 (明文，Handler 内加密)", example = "new-password", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}
