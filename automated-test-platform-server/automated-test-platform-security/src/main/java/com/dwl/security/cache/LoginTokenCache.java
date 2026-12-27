package com.dwl.security.cache;

import com.dwl.common.config.SecurityProperties;
import com.dwl.common.constant.system.RedisKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 登录令牌缓存
 * <p>
 * 基于 Redis 缓存的登录令牌，按配置的 TTL 自动过期（默认 8 小时），每个用户
 * 只保留最新一次登录的令牌（后登录覆盖先登录，旧令牌失效）。
 * Key 格式：auth:login:token:{userId}
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        登录令牌缓存
        
        基于 Redis 缓存的登录令牌，按配置的 TTL 自动过期（默认 8 小时），每个用户
        只保留最新一次登录的令牌（后登录覆盖先登录，旧令牌失效）。
        Key 格式：auth:login:token:{userId}
        """)
public class LoginTokenCache {

    /** 协作依赖：{@link StringRedisTemplate} */
    private final StringRedisTemplate redisTemplate;

    /**
     * 安全模块统一配置
     */
    private final SecurityProperties securityProperties;

    /**
     * 保存登陆令牌（会覆盖旧令牌，8 小时 TTL
     *
     * @param userId 用户 ID
     * @param token  访问令牌
     */
    public void store(Long userId, String token) {
        redisTemplate.opsForValue().set(RedisKey.LOGIN_TOKEN + userId, token, securityProperties.loginToken().ttl());
    }

    /**
     * 校验令牌是否为用户当前有效的令牌
     *
     * @param userId 用户 ID
     * @param token  访问令牌
     * @return true 表示有效
     */
    public boolean validate(Long userId, String token) {
        if (Objects.isNull(userId)) {
            return false;
        }
        String cacheValue = redisTemplate.opsForValue().get(RedisKey.LOGIN_TOKEN + userId);
        return token.equals(cacheValue);
    }

    /**
     * 删除令牌
     *
     * @param userId 用户 ID
     */
    public void evict(Long userId) {
        redisTemplate.delete(RedisKey.LOGIN_TOKEN + userId);
        log.debug("登录令牌已移除：userId={}", userId);
    }

    /**
     * 获取令牌过期时间（秒）
     *
     * @return 过期时间（秒）
     */
    public long getTtlSeconds() {
        return securityProperties.loginToken().ttl().toSeconds();
    }

}
