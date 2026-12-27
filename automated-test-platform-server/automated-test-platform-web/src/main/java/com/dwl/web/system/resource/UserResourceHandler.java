package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.user.CreateUserCommand;
import com.dwl.service.system.application.command.user.DeleteUserCommand;
import com.dwl.service.system.application.command.user.ResetPasswordCommand;
import com.dwl.service.system.application.command.user.UpdateUserCommand;
import com.dwl.service.system.application.query.user.UserDetailQuery;
import com.dwl.service.system.application.query.user.UserPageQuery;
import com.dwl.service.system.application.service.user.UserApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_USER_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_USER_WRITE;

/**
 * 用户资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class UserResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link UserApplicationService} */
    private final UserApplicationService userApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return SystemResourceType.USER.getCode();
    }

    /**
     * 返回读取权限码
     *
     * @return 读取权限码
     */
    @Override
    public String readAuthority() {
        return SYSTEM_USER_READ;
    }

    /**
     * 返回写入权限码
     *
     * @return 写入权限码
     */
    @Override
    public String writeAuthority() {
        return SYSTEM_USER_WRITE;
    }

    /**
     * 处理用户查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case PAGE -> userApplicationService.pageUsers(binder.bindPage(request, UserPageQuery.class));
            case DETAIL -> userApplicationService.getUserDetail(
                    UserDetailQuery.builder().userId(binder.requireId(request)).build());
            case null, default -> throw binder.unsupported("用户查询", request.operation());
        };
    }

    /**
     * 处理用户写入操作
     *
     * @param request 系统动作请求
     * @return 写入结果
     */
    @Override
    public Object command(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case CREATE -> String.valueOf(userApplicationService.createUser(
                    binder.bind(request, CreateUserCommand.class)));
            case UPDATE -> {
                UpdateUserCommand command = binder.bindWithId(request, UpdateUserCommand.class, "userId");
                userApplicationService.updateUser(command);
                yield null;
            }
            case DELETE -> {
                userApplicationService.deleteUser(DeleteUserCommand.builder()
                        .userId(binder.requireId(request)).build());
                yield null;
            }
            case RESET_PASSWORD -> {
                ResetPasswordCommand command = binder.bindWithId(request, ResetPasswordCommand.class, "userId");
                userApplicationService.resetPassword(command);
                yield null;
            }
            case null, default -> throw binder.unsupported("用户操作", request.operation());
        };
    }
}
