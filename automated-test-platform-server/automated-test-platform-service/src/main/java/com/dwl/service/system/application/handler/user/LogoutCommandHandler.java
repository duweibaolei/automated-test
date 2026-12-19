package com.dwl.service.system.application.handler.user;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.security.cache.LoginTokenCache;
import com.dwl.security.jwt.JwtUtil;
import com.dwl.service.system.application.command.user.LogoutCommand;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 退出登录命令处理器
 * <p>
 * 应用层写操作处理器，负责编排基础设施组件完成用户登出用例
 * 流程：解析令牌获取用户 ID -> 校验令牌为用户当前有效令牌 -> 从 Redis 移除令牌
 * 注意：令牌缓存为"每用户仅保留最新令牌", 故仅当传入令牌即当前有效令牌时才移除，
 * 若令牌已被新登录覆盖或已过期则幂等返回成功，不影响用户最新会话
 * 令牌属基础设施关注点，不涉及聚合根业务规则，Handler 直接编排基础设施
 *
 * @Author ByDWL
 */
@Schema(description = """
        退出登录命令处理器
        
        应用层写操作处理器，负责编排基础设施组件完成用户登出用例
        流程：解析令牌获取用户 ID -> 校验令牌为用户当前有效令牌 -> 从 Redis 移除令牌
        注意：令牌缓存为"每用户仅保留最新令牌", 故仅当传入令牌即当前有效令牌时才移除，若令牌已被新登录覆盖或已过期则幂等返回成功，不影响用户最新会话
        令牌属基础设施关注点，不涉及聚合根业务规则，Handler 直接编排基础设施
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class LogoutCommandHandler {

    private final JwtUtil jwtUtil;
    private final LoginTokenCache loginTokenCache;

    /**
     * 处理退出登录命令
     *
     * @param command 退出登录命令
     */
    public void handle(LogoutCommand command) {
        // 1. 解析令牌获取用户 ID
        Long userId;
        try {
            userId = jwtUtil.getUserIdFromToken(command.getToken());
        } catch (ExpiredJwtException e) {
            // 令牌已过期，Redis 中对应缓存（同生命周期）必然已不存在，幂等返回成功
            log.info("退出登录已忽略，令牌已过期");
            return;
        } catch (JwtException e) {
            log.warn("退出登录失败，令牌无效：{}", e.getMessage());
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }

        // 2. 仅当令牌为用户当前有效令牌时移除（防止误删新会话的令牌）
        if (loginTokenCache.validate(userId, command.getToken())) {
            loginTokenCache.evict(userId);
            log.info("用户已退出登录：userId={}", userId);
        } else {
            log.info("退出登录已忽略，令牌不是当前有效令牌：userId={}", userId);
        }
    }
}
