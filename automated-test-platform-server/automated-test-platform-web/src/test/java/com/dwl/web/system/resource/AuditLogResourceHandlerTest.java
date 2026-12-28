package com.dwl.web.system.resource;

import com.dwl.service.system.application.service.audit.AuditLogApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

/**
 * 审计日志资源处理器测试
 * <p>
 * 审计日志含操作人与客户端信息，读取必须使用独立权限码而非登录即读
 *
 * @Author ByDWL
 */
class AuditLogResourceHandlerTest {

    /**
     * 审计日志读取应返回独立权限码，且不开放写操作
     */
    @Test
    @DisplayName("审计日志读取需要独立权限码")
    void readAuthorityShouldRequireAuditReadPermission() {
        AuditLogResourceHandler handler = new AuditLogResourceHandler(
                mock(AuditLogApplicationService.class), mock(SystemActionBinder.class));
        SystemResourceRegistry registry = new SystemResourceRegistry(List.of(handler));

        assertEquals("system:audit:read", registry.readAuthority("auditLog"));
        assertNull(registry.writeAuthority("auditLog"));
    }
}