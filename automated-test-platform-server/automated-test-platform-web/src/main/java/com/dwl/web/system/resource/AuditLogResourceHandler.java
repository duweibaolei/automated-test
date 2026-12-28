package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.query.audit.AuditLogPageQuery;
import com.dwl.service.system.application.service.audit.AuditLogApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_AUDIT_READ;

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
@SystemResource(value = SystemResourceType.AUDIT_LOG, readAuthority = SYSTEM_AUDIT_READ)
public class AuditLogResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link AuditLogApplicationService} */
    private final AuditLogApplicationService auditLogApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 分页查询审计日志
     *
     * @param request 系统动作请求
     * @return 审计日志分页结果
     */
    @ResourceOperation(ActionOperation.PAGE)
    public Object page(SystemActionRequest request) {
        AuditLogPageQuery query = binder.bindPage(request, AuditLogPageQuery.class);
        return auditLogApplicationService.page(query);
    }
}
