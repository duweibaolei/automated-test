package com.dwl.security.jwt;

import com.dwl.common.config.SecurityProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * JWT 工具测试
 * <p>
 * 校验密钥缺失、密钥过短与正常签发解析三类行为。
 *
 * @Author ByDWL
 */
class JwtUtilTest {

    /**
     * 合法密钥，长度满足 HMAC-SHA256 的 32 字节要求
     */
    private static final String VALID_SECRET = "atp-test-secret-key-with-32-bytes-minimum";

    @Test
    @DisplayName("密钥缺失时启动即失败")
    void shouldFailWhenSecretMissing() {
        SecurityProperties properties = new SecurityProperties(
                new SecurityProperties.Jwt("", 24), new SecurityProperties.LoginToken(8));

        assertThatThrownBy(() -> new JwtUtil(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SECURITY_JWT_SECRET");
    }

    @Test
    @DisplayName("密钥不足 32 字节时启动即失败")
    void shouldFailWhenSecretTooShort() {
        SecurityProperties properties = new SecurityProperties(
                new SecurityProperties.Jwt("short-secret", 24), new SecurityProperties.LoginToken(8));

        assertThatThrownBy(() -> new JwtUtil(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 字节");
    }

    @Test
    @DisplayName("合法密钥可签发并解析令牌")
    void shouldGenerateAndParseToken() {
        SecurityProperties properties = new SecurityProperties(
                new SecurityProperties.Jwt(VALID_SECRET, 24), new SecurityProperties.LoginToken(8));
        JwtUtil jwtUtil = new JwtUtil(properties);

        String token = jwtUtil.generateToken(1L, "admin");
        Claims claims = jwtUtil.parseToken(token);

        assertThat(jwtUtil.getUserIdFromToken(token)).isEqualTo(1L);
        assertThat(claims.getSubject()).isEqualTo("admin");
    }
}
