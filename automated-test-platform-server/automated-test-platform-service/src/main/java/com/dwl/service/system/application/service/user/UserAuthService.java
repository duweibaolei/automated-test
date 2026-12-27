package com.dwl.service.system.application.service.user;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.system.application.command.user.LoginUserCommand;
import com.dwl.service.system.application.command.user.LogoutCommand;
import com.dwl.service.system.application.command.user.RefreshTokenCommand;
import com.dwl.service.system.application.handler.user.command.auth.LoginUserCommandHandler;
import com.dwl.service.system.application.handler.user.command.auth.LogoutCommandHandler;
import com.dwl.service.system.application.handler.user.command.auth.RefreshTokenCommandHandler;
import com.dwl.service.system.application.vo.auth.LoginVO;
import com.dwl.service.system.application.vo.auth.TokenVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户认证应用服务
 * <p>
 * 负责登录、刷新令牌与退出登录的 CommandHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        用户认证应用服务
        
        负责登录、刷新令牌与退出登录的 CommandHandler 编排，不包含业务规则
        """)
public class UserAuthService implements ApplicationService {

    /** 协作依赖：{@link LoginUserCommandHandler} */
    private final LoginUserCommandHandler loginUserCommandHandler;
    /** 协作依赖：{@link RefreshTokenCommandHandler} */
    private final RefreshTokenCommandHandler refreshTokenCommandHandler;
    /** 协作依赖：{@link LogoutCommandHandler} */
    private final LogoutCommandHandler logoutCommandHandler;

    /**
     * 用户登录
     *
     * @param command 用户登录命令
     * @return 登录结果（令牌与用户信息）
     */
    public LoginVO login(LoginUserCommand command) {
        log.info("用户登录：username={}", command.getUsername());
        return loginUserCommandHandler.handle(command);
    }

    /**
     * 刷新令牌
     *
     * @param command 刷新令牌命令
     * @return 令牌结果（令牌 + 类型 + 过期时间）
     */
    public TokenVO refreshToken(RefreshTokenCommand command) {
        log.info("刷新令牌");
        return refreshTokenCommandHandler.handle(command);
    }

    /**
     * 退出登录
     *
     * @param command 退出登录命令
     */
    public void logout(LogoutCommand command) {
        log.info("退出登录");
        logoutCommandHandler.handle(command);
    }
}