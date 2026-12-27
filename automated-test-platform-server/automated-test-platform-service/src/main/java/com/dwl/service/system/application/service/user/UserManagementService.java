package com.dwl.service.system.application.service.user;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.service.system.application.command.user.CreateUserCommand;
import com.dwl.service.system.application.command.user.DeleteUserCommand;
import com.dwl.service.system.application.command.user.ResetPasswordCommand;
import com.dwl.service.system.application.command.user.UpdateUserCommand;
import com.dwl.service.system.application.handler.user.command.account.CreateUserCommandHandler;
import com.dwl.service.system.application.handler.user.command.account.DeleteUserCommandHandler;
import com.dwl.service.system.application.handler.user.command.account.ResetPasswordCommandHandler;
import com.dwl.service.system.application.handler.user.command.account.UpdateUserCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户管理写操作应用服务
 * <p>
 * 负责用户创建、更新、重置密码与删除的 CommandHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        用户管理写操作应用服务
        
        负责用户创建、更新、重置密码与删除的 CommandHandler 编排，不包含业务规则
        """)
public class UserManagementService implements ApplicationService {

    /** 协作依赖：{@link CreateUserCommandHandler} */
    private final CreateUserCommandHandler createUserCommandHandler;
    /** 协作依赖：{@link UpdateUserCommandHandler} */
    private final UpdateUserCommandHandler updateUserCommandHandler;
    /** 协作依赖：{@link ResetPasswordCommandHandler} */
    private final ResetPasswordCommandHandler resetPasswordCommandHandler;
    /** 协作依赖：{@link DeleteUserCommandHandler} */
    private final DeleteUserCommandHandler deleteUserCommandHandler;

    /**
     * 创建用户
     *
     * @param command 创建用户命令
     * @return 新用户 ID
     */
    public Long createUser(CreateUserCommand command) {
        log.info("创建用户：username={}", command.get(User::getUsername));
        return createUserCommandHandler.handle(command);
    }

    /**
     * 更新用户（资料：真实姓名/邮箱/头像，状态：启用/禁用）
     *
     * @param command 更新用户命令（仅更新非空字段）
     */
    public void updateUser(UpdateUserCommand command) {
        log.info("更新用户：userId={}", command.getUserId());
        updateUserCommandHandler.handle(command);
    }

    /**
     * 重置密码
     *
     * @param command 重置密码命令
     */
    public void resetPassword(ResetPasswordCommand command) {
        log.info("重置用户密码：userId={}", command.getUserId());
        resetPasswordCommandHandler.handle(command);
    }

    /**
     * 删除用户（逻辑删除）
     *
     * @param command 删除用户命令
     */
    public void deleteUser(DeleteUserCommand command) {
        log.info("删除用户：userId={}", command.getUserId());
        deleteUserCommandHandler.handle(command);
    }
}