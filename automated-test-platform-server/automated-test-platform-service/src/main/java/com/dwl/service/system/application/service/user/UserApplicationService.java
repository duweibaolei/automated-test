package com.dwl.service.system.application.service.user;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.service.system.application.command.user.*;
import com.dwl.service.system.application.handler.user.*;
import com.dwl.service.system.application.query.user.UserDetailQuery;
import com.dwl.service.system.application.query.user.UserPageQuery;
import com.dwl.service.system.application.vo.auth.LoginVO;
import com.dwl.service.system.application.vo.auth.TokenVO;
import com.dwl.service.system.application.vo.user.UserVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户应用服务
 * <p>
 * 系统管理域的应用服务入口，Controller 唯一依赖的对象
 * 负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
 * 写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
 *
 * @Author ByDWL
 */
@Schema(description = """
        用户应用服务
        
        系统管理域的应用服务入口，Controller 唯一依赖的对象
        负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
        写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class UserApplicationService implements ApplicationService {

    /* ============================================================
     *  命令处理器（写操作）
     * ============================================================ */
    private final CreateUserCommandHandler createUserCommandHandler;
    private final UpdateUserCommandHandler updateUserCommandHandler;
    private final DeleteUserCommandHandler deleteUserCommandHandler;
    private final ResetPasswordCommandHandler resetPasswordCommandHandler;
    private final LoginUserCommandHandler loginUserCommandHandler;
    private final RefreshTokenCommandHandler refreshTokenCommandHandler;
    private final LogoutCommandHandler logoutCommandHandler;

    /* ============================================================
     *  查询处理器（读操作）
     * ============================================================ */
    private final UserPageQueryHandler userPageQueryHandler;
    private final UserDetailQueryHandler userDetailQueryHandler;

    /* ================================================================
     * 写操作
     * ================================================================ */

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

    /**
     * 用户登录
     *
     * @param command 用户登录命令
     * @return 登录结果（令牌与用户信息）
     */
    public LoginVO login(LoginUserCommand command) {
        log.info("用户登录：username={}", command.getUsername());
        return loginUserCommandHandler.handle(command);
    }

    /**
     * 刷新令牌
     *
     * @param command 刷新令牌命令
     * @return 令牌结果 (令牌 + 类型 + 过期时间)
     */
    public TokenVO refreshToken(RefreshTokenCommand command) {
        log.info("刷新令牌");
        return refreshTokenCommandHandler.handle(command);
    }

    /**
     * 退出登录
     *
     * @param command 退出登录命令
     */
    public void logout(LogoutCommand command) {
        log.info("退出登录");
        logoutCommandHandler.handle(command);
    }

    /* ================================================================
     * 读操作
     * ================================================================ */

    /**
     * 分页查询用户
     *
     * @param query 用户分页查询
     * @return 分页用户列表
     */
    public PageResult<UserVO> pageUsers(UserPageQuery query) {
        return userPageQueryHandler.handle(query);
    }

    /**
     * 查询用户详情（含角色）
     *
     * @param query 用户详情查询
     * @return 用户详情 VO
     */
    public UserVO getUserDetail(UserDetailQuery query) {
        return userDetailQueryHandler.handle(query);
    }
}
