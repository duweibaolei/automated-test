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
public class RoleResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link RoleApplicationService} */
    private final RoleApplicationService roleApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return SystemResourceType.ROLE.getCode();
    }

    /**
     * 返回读取权限码
     *
     * @return 读取权限码
     */
    @Override
    public String readAuthority() {
        return SYSTEM_ROLE_READ;
    }

    /**
     * 返回写入权限码
     *
     * @return 写入权限码
     */
    @Override
    public String writeAuthority() {
        return SYSTEM_ROLE_WRITE;
    }

    /**
     * 处理角色查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case LIST -> roleApplicationService.listRoles();
            case DETAIL -> roleApplicationService.getRoleDetail(
                    RoleDetailQuery.builder().roleId(binder.requireId(request)).build());
            case null, default -> throw binder.unsupported("角色查询", request.operation());
        };
    }

    /**
     * 处理角色写入操作
     *
     * @param request 系统动作请求
     * @return 写入结果
     */
    @Override
    public Object command(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case CREATE -> String.valueOf(roleApplicationService.createRole(
                    binder.bind(request, CreateRoleCommand.class)));
            case UPDATE -> {
                UpdateRoleCommand command = binder.bindWithId(request, UpdateRoleCommand.class, "roleId");
                roleApplicationService.updateRole(command);
                yield null;
            }
            case DELETE -> {
                roleApplicationService.deleteRole(DeleteRoleCommand.builder()
                        .roleId(binder.requireId(request)).build());
                yield null;
            }
            case null, default -> throw binder.unsupported("角色操作", request.operation());
        };
    }
}
