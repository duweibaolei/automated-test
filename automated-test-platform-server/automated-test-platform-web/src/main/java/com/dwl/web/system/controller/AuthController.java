package com.dwl.web.system.controller;

import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.result.R;
import com.dwl.security.jwt.BearerTokenResolver;
import com.dwl.service.system.application.command.user.LoginUserCommand;
import com.dwl.service.system.application.command.user.LogoutCommand;
import com.dwl.service.system.application.command.user.RefreshTokenCommand;
import com.dwl.service.system.application.service.permission.UserPermissionQueryService;
import com.dwl.service.system.application.service.user.UserApplicationService;
import com.dwl.service.system.application.vo.auth.LoginVO;
import com.dwl.service.system.application.vo.auth.TokenVO;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;

import static com.dwl.common.constant.system.SecurityConstant.AUTHORIZATION_HEADER;

/**
 * 认证动作提供器
 * <p>
 * 提供登录、令牌刷新、退出登录和当前用户权限查询。
 * 登录与刷新仅允许通过开放动作入口匿名调用，其余动作需要认证。
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "auth")
@RequiredArgsConstructor
@Tag(name = "认证管理", description = """
        认证动作提供器
        
        提供登录、令牌刷新、退出登录和当前用户权限查询。
        登录与刷新仅允许通过开放动作入口匿名调用，其余动作需要认证。
        """)
public class AuthController implements ApiActionProvider {

    /** 协作依赖：{@link UserApplicationService} */
    private final UserApplicationService userApplicationService;
    /** 协作依赖：{@link UserPermissionQueryService} */
    private final UserPermissionQueryService userPermissionQueryService;

    /**
     * 用户登录
     *
     * @param command 登录请求
     * @return 登录结果
     */
    @ApiAction(value = "login", open = true)
    @AuditLog(module = "system", action = "user_login", targetType = "user")
    @Operation(summary = "用户登录", description = "校验用户名和密码并返回访问令牌与当前用户信息")
    public R<LoginVO> login(@Valid @AuditTargetId LoginUserCommand command) {
        return R.ok(userApplicationService.login(command));
    }

    /**
     * 刷新访问令牌
     *
     * @param authorization Authorization 请求头
     * @return 新令牌信息
     */
    @ApiAction(value = "refresh", open = true)
    @Operation(summary = "刷新访问令牌", description = "校验当前有效令牌并签发新令牌，旧令牌随即失效")
    public R<TokenVO> refresh(
            @RequestHeader(AUTHORIZATION_HEADER) String authorization) {
        String token = BearerTokenResolver.resolve(authorization);
        return R.ok(userApplicationService.refreshToken(RefreshTokenCommand.of(token)));
    }

    /**
     * 退出登录
     *
     * @param authorization Authorization 请求头
     */
    @ApiAction("logout")
    @AuditLog(module = "system", action = "user_logout", targetType = "user")
    @Operation(summary = "退出登录", description = "移除当前用户的登录令牌，重复退出保持幂等")
    public void logout(
            @RequestHeader(AUTHORIZATION_HEADER) String authorization) {
        userApplicationService.logout(LogoutCommand.of(BearerTokenResolver.resolve(authorization)));
        R.ok();
    }

    /**
     * 查询当前用户权限编码
     *
     * @param authentication 当前认证信息，主体为用户 ID
     * @return 权限编码列表
     */
    @ApiAction("permissions")
    @Operation(summary = "查询当前用户权限", description = "根据令牌中的用户 ID 查询其全部有效权限编码")
    public R<List<String>> permissions(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return R.ok(userPermissionQueryService.queryPermissionCodes(userId));
    }
}
