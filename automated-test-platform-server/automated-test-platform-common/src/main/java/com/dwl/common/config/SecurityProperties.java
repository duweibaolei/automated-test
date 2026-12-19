package com.dwl.common.config;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.Objects;

import static com.dwl.common.constant.system.SecurityConstant.DEFAULT_JWT_TTL_HOURS;
import static com.dwl.common.constant.system.SecurityConstant.DEFAULT_LOGIN_TOKEN_TTL_HOURS;

/**
 * 安全模块统一配置项
 * <p>
 * 集中管理安全模块配置，未配置的项使用内置默认值，配置前缀为 security。
 *
 * @param jwt        JWT 配置
 * @param loginToken 登录令牌配置
 * @Author ByDWL
 */
@ConfigurationProperties(prefix = "security")
@Schema(description = """
        安全模块统一配置项
        
        集中管理安全模块配置，未配置的项使用内置默认值，配置前缀为 security。
        """)
public record SecurityProperties(Jwt jwt, LoginToken loginToken) {

    /**
     * 统一化配置，未提供的配置项使用默认值
     *
     * @param jwt        JWT 配置，为空时使用默认配置
     * @param loginToken 登录令牌配置，为空时使用默认配置
     */
    public SecurityProperties {
        jwt = Objects.requireNonNullElse(jwt, new Jwt("", DEFAULT_JWT_TTL_HOURS));
        loginToken = Objects.requireNonNullElse(loginToken, new LoginToken(DEFAULT_LOGIN_TOKEN_TTL_HOURS));
    }

    /**
     * JWT 配置
     *
     * @param secret   签名密钥（环境变量 SECURITY_JWT_SECRET），留空则启动失败
     * @param ttlHours 令牌有效期（小时）
     */
    @Schema(description = "JWT 配置")
    public record Jwt(
            @Schema(description = "签名密钥（环境变量 SECURITY_JWT_SECRET），留空则启动失败")
            String secret,
            @Schema(description = "令牌有效期（小时）",
                    example = "24")
            @DefaultValue("24")
            long ttlHours) {

        /**
         * 令牌有效期
         *
         * @return Duration 形式的有效期
         */
        public Duration ttl() {
            return Duration.ofHours(ttlHours);
        }
    }

    /**
     * 登录令牌配置
     *
     * @param ttlHours 令牌过期时间（小时）
     */
    @Schema(description = "登录令牌配置")
    public record LoginToken(
            @Schema(description = "令牌过期时间（小时）",
                    example = "8")
            @DefaultValue("8")
            long ttlHours) {

        /**
         * 令牌过期时长
         *
         * @return Duration 形式的过期时间
         */
        public Duration ttl() {
            return Duration.ofHours(ttlHours);
        }
    }
}
