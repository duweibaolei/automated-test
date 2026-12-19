package com.dwl.security.jwt;


import com.dwl.common.config.SecurityProperties;
import com.dwl.common.util.StringUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

import static com.dwl.common.constant.system.SecurityConstant.CLAIM_USER_ID;
import static com.dwl.common.constant.system.SecurityConstant.JWT_MIN_SECRET_BYTES;

/**
 * JWT 工具类
 * <p>
 * 提供 JWT 令牌的生成、解析和验证功能。
 * 密钥与有效期来自 SecurityProperties（security.jwt.*），
 * 密钥缺失或长度不足时启动即失败，避免运行期才暴露。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        JWT 工具类
        
        提供 JWT 令牌的生成、解析和验证功能。
        密钥与有效期来自 SecurityProperties（security.jwt.*），
        密钥缺失或长度不足时启动即失败，避免运行期才暴露。
        """)
public class JwtUtil {

    /**
     * 签名密钥（构造时一次性派生，避免每次调用重建）
     */
    private final SecretKey signingKey;

    /**
     * 令牌默认有效期
     */
    private final Duration defaultTtl;

    /**
     * 构造函数：解析并校验 JWT 配置
     *
     * @param properties 安全模块统一配置
     * @throws IllegalStateException 密钥未配置或长度不足时抛出
     */
    public JwtUtil(SecurityProperties properties) {
        // 密钥必须显式提供（环境变量 SECURITY_JWT_SECRET），不内置默认密钥
        String secret = properties.jwt().secret();
        if (StringUtils.isNullOrEmpty(secret)) {
            throw new IllegalStateException(
                    "security.jwt.secret 未配置，请通过环境变量 SECURITY_JWT_SECRET 提供");
        }
        // HMAC-SHA256 要求密钥至少 32 字节
        if (secret.getBytes(StandardCharsets.UTF_8).length < JWT_MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "security.jwt.secret 长度不足，需至少 32 字节（HMAC-SHA256）");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.defaultTtl = properties.jwt().ttl();
        log.info("JWT 已启用，默认有效期：{}", defaultTtl);
    }

    /**
     * 生成 JWT 令牌（使用配置的默认有效期）
     *
     * @param userId   用户 ID
     * @param username 用户名
     * @return JWT 令牌
     */
    public String generateToken(Long userId, String username) {
        return generateToken(userId, username, defaultTtl.toMillis());
    }

    /**
     * 生成 JWT 令牌（自定义过期时间）
     *
     * @param userId           用户 ID
     * @param username         用户名
     * @param expirationMillis 过期时间（毫秒）
     * @return JWT 令牌
     */
    public String generateToken(Long userId, String username, long expirationMillis) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMillis);

        log.debug("生成 JWT 令牌：userId={}, username={}", userId, username);

        return Jwts.builder()
                .subject(username)
                .claim(CLAIM_USER_ID, userId)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();
    }

    /**
     * 解析 JWT 令牌
     *
     * @param token JWT 令牌
     * @return Claims 对象
     * @throws io.jsonwebtoken.JwtException 令牌无效或已过期时抛出
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 JWT 令牌中获取用户 ID
     *
     * @param token JWT 令牌
     * @return 用户 ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get(CLAIM_USER_ID, Long.class);
    }

}
