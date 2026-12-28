package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.permission.CreatePermissionCommand;
import com.dwl.service.system.application.command.permission.DeletePermissionCommand;
import com.dwl.service.system.application.command.permission.UpdatePermissionCommand;
import com.dwl.service.system.application.query.permission.PermissionDetailQuery;
import com.dwl.service.system.application.query.permission.PermissionTreeQuery;
import com.dwl.service.system.application.service.permission.PermissionApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_PERMISSION_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_PERMISSION_WRITE;

/**
 * 权限资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
@SystemResource(value = SystemResourceType.PERMISSION,
        readAuthority = SYSTEM_PERMISSION_READ, writeAuthority = SYSTEM_PERMISSION_WRITE)
public class PermissionResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link PermissionApplicationService} */
    private final PermissionApplicationService permissionApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 查询权限树
     *
     * @param request 系统动作请求
     * @return 权限树
     */
    @ResourceOperation(ActionOperation.TREE)
    public Object tree(SystemActionRequest request) {
        return permissionApplicationService.tree(binder.bind(request, PermissionTreeQuery.class));
    }

    /**
     * 查询权限详情
     *
     * @param request 系统动作请求
     * @return 权限详情
     */
    @ResourceOperation(ActionOperation.DETAIL)
    public Object detail(SystemActionRequest request) {
        return permissionApplicationService.getDetail(
                PermissionDetailQuery.builder().permissionId(binder.requireId(request)).build());
    }

    /**
     * 创建权限
     *
     * @param request 系统动作请求
     * @return 新权限 ID
     */
    @ResourceOperation(value = ActionOperation.CREATE, write = true)
    public Object create(SystemActionRequest request) {
        return String.valueOf(permissionApplicationService.create(
                binder.bind(request, CreatePermissionCommand.class)));
    }

    /**
     * 更新权限
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.UPDATE, write = true)
    public Object update(SystemActionRequest request) {
        UpdatePermissionCommand command = binder.bindWithId(
                request, UpdatePermissionCommand.class, "permissionId");
        permissionApplicationService.update(command);
        return null;
    }

    /**
     * 删除权限
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE, write = true)
    public Object delete(SystemActionRequest request) {
        permissionApplicationService.delete(DeletePermissionCommand.builder()
                .permissionId(binder.requireId(request)).build());
        return null;
    }
}
