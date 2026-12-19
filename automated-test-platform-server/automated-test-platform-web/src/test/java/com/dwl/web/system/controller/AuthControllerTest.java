package com.dwl.web.system.controller;

import com.dwl.service.system.application.command.user.LoginUserCommand;
import com.dwl.service.system.application.command.user.RefreshTokenCommand;
import com.dwl.service.system.application.service.permission.UserPermissionQueryService;
import com.dwl.service.system.application.service.user.UserApplicationService;
import com.dwl.service.system.application.vo.auth.LoginVO;
import com.dwl.service.system.application.vo.auth.TokenVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * 认证动作提供器测试
 * <p>
 * 验证登录命令绑定后的应用服务委派、Bearer 令牌解析和当前用户权限来源。
 *
 * @Author ByDWL
 */
class AuthControllerTest {

    /**
     * 用户应用服务模拟对象
     */
    private UserApplicationService userApplicationService;

    /**
     * 权限查询应用服务模拟对象
     */
    private UserPermissionQueryService userPermissionQueryService;

    /**
     * 被测控制器
     */
    private AuthController authController;

    /**
     * 初始化模拟对象
     */
    @BeforeEach
    void setUp() {
        userApplicationService = mock(UserApplicationService.class);
        userPermissionQueryService = mock(UserPermissionQueryService.class);
        authController = new AuthController(userApplicationService, userPermissionQueryService);
    }

    @Test
    @DisplayName("登录动作返回令牌与用户信息")
    void loginShouldDelegateCommand() {
        LoginUserCommand command = LoginUserCommand.builder()
                .username("admin").password("test-password").build();
        LoginVO loginVO = LoginVO.builder().token("test-token").userId("1").username("admin").build();
        when(userApplicationService.login(command)).thenReturn(loginVO);

        LoginVO result = authController.login(command).getData();

        assertEquals("test-token", result.getToken());
        verify(userApplicationService).login(command);
    }

    @Test
    @DisplayName("刷新动作从 Authorization 头提取令牌")
    void refreshShouldResolveBearerToken() {
        when(userApplicationService.refreshToken(any(RefreshTokenCommand.class)))
                .thenReturn(TokenVO.builder().token("new-token").build());

        TokenVO result = authController.refresh("Bearer old-token").getData();

        assertEquals("new-token", result.getToken());
        verify(userApplicationService).refreshToken(
                argThat(command -> "old-token".equals(command.getOldToken())));
    }

    @Test
    @DisplayName("退出动作从 Authorization 头提取令牌")
    void logoutShouldResolveBearerToken() {
        authController.logout("Bearer current-token");

        verify(userApplicationService).logout(
                argThat(command -> "current-token".equals(command.getToken())));
    }

    @Test
    @DisplayName("权限动作只查询当前认证用户")
    void permissionsShouldUseCurrentUserId() {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(7L, null, List.of());
        when(userPermissionQueryService.queryPermissionCodes(7L))
                .thenReturn(List.of("test:case:read"));

        List<String> permissions = authController.permissions(authentication).getData();

        assertEquals(List.of("test:case:read"), permissions);
        verify(userPermissionQueryService).queryPermissionCodes(7L);
    }
}
