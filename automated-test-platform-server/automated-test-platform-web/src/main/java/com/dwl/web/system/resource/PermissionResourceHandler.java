package com.dwl.web.system.resource;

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

import static com.dwl.common.constant.common.ActionConstant.*;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_PERMISSION_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_PERMISSION_WRITE;
import static com.dwl.common.constant.system.SystemResourceConstant.PERMISSION;

/**
 * 权限资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class PermissionResourceHandler implements SystemResourceHandler {

    private final PermissionApplicationService permissionApplicationService;
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return PERMISSION;
    }

    /**
     * 返回读取权限码
     *
     * @return 读取权限码
     */
    @Override
    public String readAuthority() {
        return SYSTEM_PERMISSION_READ;
    }

    /**
     * 返回写入权限码
     *
     * @return 写入权限码
     */
    @Override
    public String writeAuthority() {
        return SYSTEM_PERMISSION_WRITE;
    }

    /**
     * 处理权限查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        return switch (request.operation()) {
            case TREE -> permissionApplicationService.tree(binder.bind(request, PermissionTreeQuery.class));
            case DETAIL -> permissionApplicationService.getDetail(
                    PermissionDetailQuery.builder().permissionId(binder.requireId(request)).build());
            default -> throw binder.unsupported("权限查询", request.operation());
        };
    }

    /**
     * 处理权限写入操作
     *
     * @param request 系统动作请求
     * @return 写入结果
     */
    @Override
    public Object command(SystemActionRequest request) {
        return switch (request.operation()) {
            case CREATE -> String.valueOf(permissionApplicationService.create(
                    binder.bind(request, CreatePermissionCommand.class)));
            case UPDATE -> {
                UpdatePermissionCommand command = binder.bindWithId(
                        request, UpdatePermissionCommand.class, "permissionId");
                permissionApplicationService.update(command);
                yield null;
            }
            case DELETE -> {
                permissionApplicationService.delete(DeletePermissionCommand.builder()
                        .permissionId(binder.requireId(request)).build());
                yield null;
            }
            default -> throw binder.unsupported("权限操作", request.operation());
        };
    }
}
