package com.dwl.web.system.resource;

import com.dwl.service.system.application.query.audit.AuditLogPageQuery;
import com.dwl.service.system.application.service.audit.AuditLogApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.common.ActionConstant.PAGE;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_AUDIT_READ;
import static com.dwl.common.constant.system.SystemResourceConstant.AUDIT_LOG;

/**
 * 审计日志资源处理器
 * <p>
 * 审计日志包含操作人、客户端 IP、请求路径与失败原因，读取需独立的审计读取权限码，
 * 不再对任意登录用户开放
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class AuditLogResourceHandler implements SystemResourceHandler {

    private final AuditLogApplicationService auditLogApplicationService;
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return AUDIT_LOG;
    }

    /**
     * 返回读取权限码
     *
     * @return 读取权限码
     */
    @Override
    public String readAuthority() {
        return SYSTEM_AUDIT_READ;
    }

    /**
     * 处理审计日志查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        if (!PAGE.equals(request.operation())) {
            throw binder.unsupported("审计日志查询", request.operation());
        }
        AuditLogPageQuery query = binder.bindPage(request, AuditLogPageQuery.class);
        return auditLogApplicationService.page(query);
    }
}
