package com.dwl.model.domain.test_management.port.login;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 目标系统测试账号
 * <p>
 * 来自字典 test_user 的 JSON 配置，平台仅用于测试环境，允许明文保存密码；
 * 只作为执行指令下发给节点，不进入日志输出
 *
 * @param username    登录账号
 * @param password    明文密码
 * @param role        账号角色
 * @param displayName 账号显示名称
 * @Author ByDWL
 */
@Schema(description = """
        目标系统测试账号
        
        来自字典 test_user 的 JSON 配置，平台仅用于测试环境，允许明文保存密码；
        只作为执行指令下发给节点，不进入日志输出
        """)
public record TestUserAccount(
        @Schema(description = "登录账号") String username,
        @Schema(description = "明文密码") String password,
        @Schema(description = "账号角色") String role,
        @Schema(description = "账号显示名称") String displayName
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
