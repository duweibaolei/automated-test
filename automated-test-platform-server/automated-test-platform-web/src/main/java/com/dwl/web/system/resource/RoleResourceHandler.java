package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.role.CreateRoleCommand;
import com.dwl.service.system.application.command.role.DeleteRoleCommand;
import com.dwl.service.system.application.command.role.UpdateRoleCommand;
import com.dwl.service.system.application.query.role.RoleDetailQuery;
import com.dwl.service.system.application.service.role.RoleApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_ROLE_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_ROLE_WRITE;

/**
 * 角色资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
@SystemResource(value = SystemResourceType.ROLE,
        readAuthority = SYSTEM_ROLE_READ, writeAuthority = SYSTEM_ROLE_WRITE)
public class RoleResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link RoleApplicationService} */
    private final RoleApplicationService roleApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 查询角色列表
     *
     * @param request 系统动作请求
     * @return 角色列表
     */
    @ResourceOperation(ActionOperation.LIST)
    public Object list(SystemActionRequest request) {
        return roleApplicationService.listRoles();
    }

    /**
     * 查询角色详情
     *
     * @param request 系统动作请求
     * @return 角色详情
     */
    @ResourceOperation(ActionOperation.DETAIL)
    public Object detail(SystemActionRequest request) {
        return roleApplicationService.getRoleDetail(
                RoleDetailQuery.builder().roleId(binder.requireId(request)).build());
    }

    /**
     * 创建角色
     *
     * @param request 系统动作请求
     * @return 新角色 ID
     */
    @ResourceOperation(value = ActionOperation.CREATE, write = true)
    public Object create(SystemActionRequest request) {
        return String.valueOf(roleApplicationService.createRole(
                binder.bind(request, CreateRoleCommand.class)));
    }

    /**
     * 更新角色
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.UPDATE, write = true)
    public Object update(SystemActionRequest request) {
        UpdateRoleCommand command = binder.bindWithId(request, UpdateRoleCommand.class, "roleId");
        roleApplicationService.updateRole(command);
        return null;
    }

    /**
     * 删除角色
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE, write = true)
    public Object delete(SystemActionRequest request) {
        roleApplicationService.deleteRole(DeleteRoleCommand.builder()
                .roleId(binder.requireId(request)).build());
        return null;
    }
}
