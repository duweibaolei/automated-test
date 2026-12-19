package com.dwl.web.system.controller;

import com.dwl.common.exception.BusinessException;
import com.dwl.web.system.action.SystemActionRequest;
import com.dwl.web.system.resource.SystemResourceHandler;
import com.dwl.web.system.resource.SystemResourceRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * 系统管理统一动作提供器测试
 *
 * @Author ByDWL
 */
class SystemActionProviderTest {

    /**
     * 清理安全上下文
     */
    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("查询按资源分发并校验读取权限")
    void queryShouldDispatchWithReadAuthority() {
        SystemResourceHandler handler = mock(SystemResourceHandler.class);
        when(handler.resource()).thenReturn("user");
        when(handler.readAuthority()).thenReturn("system:user:read");
        when(handler.query(org.mockito.ArgumentMatchers.any())).thenReturn("page-result");
        SystemActionProvider provider = new SystemActionProvider(new SystemResourceRegistry(List.of(handler)));
        authenticate("system:user:read");
        SystemActionRequest request = request("user", "page");

        Object result = provider.query(request).getData();

        assertEquals("page-result", result);
        verify(handler).query(request);
    }

    @Test
    @DisplayName("缺少资源写权限时拒绝执行命令")
    void commandShouldRejectWithoutWriteAuthority() {
        SystemResourceHandler handler = mock(SystemResourceHandler.class);
        when(handler.resource()).thenReturn("user");
        when(handler.writeAuthority()).thenReturn("system:user:write");
        SystemActionProvider provider = new SystemActionProvider(new SystemResourceRegistry(List.of(handler)));
        authenticate("system:user:read");

        assertThrows(AccessDeniedException.class,
                () -> provider.command(request("user", "create")));
    }

    @Test
    @DisplayName("未知资源返回参数错误")
    void unknownResourceShouldFail() {
        SystemActionProvider provider = new SystemActionProvider(new SystemResourceRegistry(List.of()));

        assertThrows(BusinessException.class, () -> provider.query(request("unknown", "page")));
    }

    /**
     * 设置当前认证权限
     *
     * @param authority 权限码
     */
    private void authenticate(String authority) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                1L, null, List.of(new SimpleGrantedAuthority(authority)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /**
     * 构造动作请求
     *
     * @param resource  资源名
     * @param operation 操作名
     * @return 动作请求
     */
    private SystemActionRequest request(String resource, String operation) {
        return new SystemActionRequest(resource, operation, null, null, null);
    }
}
