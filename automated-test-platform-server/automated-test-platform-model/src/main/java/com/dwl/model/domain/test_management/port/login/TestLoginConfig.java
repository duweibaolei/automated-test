package com.dwl.model.domain.test_management.port.login;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 目标系统登录配置
 * <p>
 * 来自字典 test_login_config 的 JSON 配置：登录接口路径、请求参数格式、令牌提取与前端令牌存储键
 * 全部由字典驱动，生成用例与执行节点不硬编码目标系统登录细节
 *
 * @param loginPath               登录接口路径
 * @param method                  登录接口 HTTP 方法
 * @param contentType             登录请求体内容类型
 * @param requestFields           请求字段模板，值中 {username}/{password} 由测试账号替换
 * @param tokenHeader             令牌请求头名称
 * @param tokenPrefix             令牌值前缀
 * @param tokenJsonPath           登录响应中令牌的 JSON 路径
 * @param frontendTokenStorageKey 前端本地存储令牌键
 * @param testUser                用于登录的测试账号
 * @Author ByDWL
 */
@Schema(description = """
        目标系统登录配置
        
        来自字典 test_login_config 的 JSON 配置：登录接口路径、请求参数格式、令牌提取与前端令牌存储键
        全部由字典驱动，生成用例与执行节点不硬编码目标系统登录细节
        """)
public record TestLoginConfig(
        @Schema(description = "登录接口路径") String loginPath,
        @Schema(description = "登录接口 HTTP 方法") String method,
        @Schema(description = "登录请求体内容类型") String contentType,
        @Schema(description = "请求字段模板，值中 {username}/{password} 由测试账号替换")
        Map<String, String> requestFields,
        @Schema(description = "令牌请求头名称") String tokenHeader,
        @Schema(description = "令牌值前缀") String tokenPrefix,
        @Schema(description = "登录响应中令牌的 JSON 路径") String tokenJsonPath,
        @Schema(description = "前端本地存储令牌键") String frontendTokenStorageKey,
        @Schema(description = "用于登录的测试账号") TestUserAccount testUser
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
