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
@SystemResource(value = SystemResourceType.USER,
        readAuthority = SYSTEM_USER_READ, writeAuthority = SYSTEM_USER_WRITE)
public class UserResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link UserApplicationService} */
    private final UserApplicationService userApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 分页查询用户
     *
     * @param request 系统动作请求
     * @return 用户分页结果
     */
    @ResourceOperation(ActionOperation.PAGE)
    public Object page(SystemActionRequest request) {
        return userApplicationService.pageUsers(binder.bindPage(request, UserPageQuery.class));
    }

    /**
     * 查询用户详情
     *
     * @param request 系统动作请求
     * @return 用户详情
     */
    @ResourceOperation(ActionOperation.DETAIL)
    public Object detail(SystemActionRequest request) {
        return userApplicationService.getUserDetail(
                UserDetailQuery.builder().userId(binder.requireId(request)).build());
    }

    /**
     * 创建用户
     *
     * @param request 系统动作请求
     * @return 新用户 ID
     */
    @ResourceOperation(value = ActionOperation.CREATE, write = true)
    public Object create(SystemActionRequest request) {
        return String.valueOf(userApplicationService.createUser(
                binder.bind(request, CreateUserCommand.class)));
    }

    /**
     * 更新用户
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.UPDATE, write = true)
    public Object update(SystemActionRequest request) {
        UpdateUserCommand command = binder.bindWithId(request, UpdateUserCommand.class, "userId");
        userApplicationService.updateUser(command);
        return null;
    }

    /**
     * 删除用户
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE, write = true)
    public Object delete(SystemActionRequest request) {
        userApplicationService.deleteUser(DeleteUserCommand.builder()
                .userId(binder.requireId(request)).build());
        return null;
    }

    /**
     * 重置用户密码
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.RESET_PASSWORD, write = true)
    public Object resetPassword(SystemActionRequest request) {
        ResetPasswordCommand command = binder.bindWithId(
                request, ResetPasswordCommand.class, "userId");
        userApplicationService.resetPassword(command);
        return null;
    }
}
