package com.dwl.web.system.controller;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.web.system.action.SystemActionRequest;
import com.dwl.web.system.resource.ResourceOperation;
import com.dwl.web.system.resource.SystemResource;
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
        StubResourceHandler handler = new StubResourceHandler();
        SystemActionProvider provider = new SystemActionProvider(new SystemResourceRegistry(List.of(handler)));
        authenticate("system:user:read");
        SystemActionRequest request = request("user", "page");

        Object result = provider.query(request).getData();

        assertEquals("page-result", result);
        assertEquals(request, handler.lastRequest);
    }

    @Test
    @DisplayName("缺少资源写权限时拒绝执行命令")
    void commandShouldRejectWithoutWriteAuthority() {
        StubResourceHandler handler = new StubResourceHandler();
        SystemActionProvider provider = new SystemActionProvider(new SystemResourceRegistry(List.of(handler)));
        authenticate("system:user:read");

        assertThrows(AccessDeniedException.class,
                () -> provider.command(request("user", "create")));
    }

    @Test
    @DisplayName("有写权限时通过反射分发写操作")
    void commandShouldDispatchWithWriteAuthority() {
        StubResourceHandler handler = new StubResourceHandler();
        SystemActionProvider provider = new SystemActionProvider(new SystemResourceRegistry(List.of(handler)));
        authenticate("system:user:write");

        Object result = provider.command(request("user", "create")).getData();

        assertEquals("create-result", result);
    }

    @Test
    @DisplayName("未知资源返回参数错误")
    void unknownResourceShouldFail() {
        SystemActionProvider provider = new SystemActionProvider(new SystemResourceRegistry(List.of()));

        assertThrows(BusinessException.class, () -> provider.query(request("unknown", "page")));
    }

    @Test
    @DisplayName("重复资源注册时阻止启动")
    void duplicateResourceShouldFail() {
        assertThrows(IllegalStateException.class,
                () -> new SystemResourceRegistry(List.of(new StubResourceHandler(), new StubResourceHandler())));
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

    /**
     * 测试用系统资源处理器
     *
     * @Author ByDWL
     */
    @SystemResource(value = SystemResourceType.USER,
            readAuthority = "system:user:read", writeAuthority = "system:user:write")
    private static class StubResourceHandler implements SystemResourceHandler {

        /** 最近一次查询请求 */
        private SystemActionRequest lastRequest;

        /**
         * 分页查询
         *
         * @param request 系统动作请求
         * @return 分页结果
         */
        @ResourceOperation(ActionOperation.PAGE)
        public Object page(SystemActionRequest request) {
            this.lastRequest = request;
            return "page-result";
        }

        /**
         * 创建用户
         *
         * @param request 系统动作请求
         * @return 创建结果
         */
        @ResourceOperation(value = ActionOperation.CREATE, write = true)
        public Object create(SystemActionRequest request) {
            return "create-result";
        }
    }
}