package com.dwl.service.system.application.handler.user;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.security.cache.LoginTokenCache;
import com.dwl.security.jwt.JwtUtil;
import com.dwl.service.system.application.command.user.RefreshTokenCommand;
import com.dwl.service.system.application.vo.auth.TokenVO;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.SecurityConstant.BEARER_TOKEN_TYPE;
import static com.dwl.common.constant.system.SecurityConstant.CLAIM_USER_ID;

/**
 * 刷新令牌命令处理器
 * <p>
 * 应用层写操作处理器，负责编排基础设施组件完成令牌刷新用例
 * 流程：解析并校验旧令牌 -> 校验旧令牌为用户当前有效令牌
 * -> 生成新令牌（与 Redis TTL 同生命周期） -> 新令牌写入 Redis(覆盖旧令牌) -> 返回新令牌
 * 注意：令牌属基础设施关注点，不涉及聚合根业务规则，Handler 直接编排基础设施
 *
 * @Author ByDWL
 */
@Schema(description = """
        刷新令牌命令处理器
        
        应用层写操作处理器，负责编排基础设施组件完成令牌刷新用例
        流程：解析并校验旧令牌 -> 校验旧令牌为用户当前有效令牌
        -> 生成新令牌（与 Redis TTL 同生命周期） -> 新令牌写入 Redis(覆盖旧令牌) -> 返回新令牌
        注意：令牌属基础设施关注点，不涉及聚合根业务规则，Handler 直接编排基础设施
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCommandHandler {

    private final JwtUtil jwtUtil;
    private final LoginTokenCache loginTokenCache;

    /**
     * 处理刷新令牌命令
     *
     * @param command 刷新令牌命令
     * @return 令牌结果 VO
     */
    public TokenVO handle(RefreshTokenCommand command) {
        // 1. 解析旧令牌并校验签名
        Claims claims;
        try {
            claims = jwtUtil.parseToken(command.getOldToken());
        } catch (ExpiredJwtException e) {
            log.warn("刷新令牌失败，令牌已过期：{}", e.getMessage());
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        } catch (JwtException e) {
            log.warn("刷新令牌失败，令牌无效：{}", e.getMessage());
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }

        Long userId = claims.get(CLAIM_USER_ID, Long.class);
        String username = claims.getSubject();

        // 2. 校验旧令牌为用户当前有效令牌（防止用旧令牌刷新覆盖新会话）
        if (!loginTokenCache.validate(userId, command.getOldToken())) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }

        // 3. 生成新令牌（与 Redis 缓存 TTL 同生命周期）
        long ttlSeconds = loginTokenCache.getTtlSeconds();
        String newToken = jwtUtil.generateToken(userId, username, ttlSeconds * 1000);

        // 4. 新令牌写入 Redis 缓存（覆盖旧令牌，旧令牌即时失效）
        loginTokenCache.store(userId, newToken);

        log.info("令牌已刷新：userId={}，username={}", userId, username);

        return TokenVO.builder()
                .token(newToken)
                .tokenType(BEARER_TOKEN_TYPE)
                .expiresIn(ttlSeconds)
                .build();
    }
}
