package com.dwl.web.system.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.result.R;
import com.dwl.common.util.StringUtils;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import com.dwl.web.system.action.SystemActionRequest;
import com.dwl.web.system.resource.SystemResourceHandler;
import com.dwl.web.system.resource.SystemResourceRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Objects;

/**
 * 系统管理统一动作提供器
 * <p>
 * 只暴露 system.query 与 system.command，按 resource 查找处理器并校验对应资源权限。
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "system")
@RequiredArgsConstructor
@Tag(name = "系统管理", description = """
        系统管理统一动作提供器
        
        只暴露 system.query 与 system.command，按 resource 查找处理器并校验对应资源权限。
        """)
public class SystemActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link SystemResourceRegistry} */
    private final SystemResourceRegistry resourceRegistry;

    /**
     * 执行系统资源查询
     *
     * @param request 动作请求
     * @return 查询结果
     */
    @ApiAction("query")
    @Operation(summary = "查询系统资源", description = "按 resource 与 operation 查询分页、详情、列表、树或审计日志")
    public R<?> query(@Valid SystemActionRequest request) {
        SystemResourceHandler handler = resourceRegistry.get(request.resource());
        checkAuthority(handler.readAuthority());
        return R.ok(handler.query(request));
    }

    /**
     * 执行系统资源写操作
     *
     * @param request 动作请求
     * @return 写入结果
     */
    @ApiAction("command")
    @AuditLog(module = "system", action = "")
    @Operation(summary = "执行系统资源写操作", description = "按 resource 与 operation 执行创建、更新、删除及专用写操作")
    public R<?> command(@Valid @AuditTargetId @AuditActionParam SystemActionRequest request) {
        SystemResourceHandler handler = resourceRegistry.get(request.resource());
        checkAuthority(handler.writeAuthority());
        return R.ok(handler.command(request));
    }

    /**
     * 校验当前用户是否拥有资源权限
     *
     * @param authority 权限码，空值表示登录即可
     */
    private void checkAuthority(String authority) {
        if (StringUtils.isNullOrEmpty(authority)) {
            return;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean allowed = Objects.nonNull(authentication) && authentication.getAuthorities().stream()
                .anyMatch(granted -> authority.equals(granted.getAuthority()));
        if (!allowed) {
            throw new AccessDeniedException("缺少系统资源操作权限：" + authority);
        }
    }
}
