package com.dwl.service.system.application.service.user;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.system.application.command.user.CreateUserCommand;
import com.dwl.service.system.application.command.user.DeleteUserCommand;
import com.dwl.service.system.application.command.user.LoginUserCommand;
import com.dwl.service.system.application.command.user.LogoutCommand;
import com.dwl.service.system.application.command.user.RefreshTokenCommand;
import com.dwl.service.system.application.command.user.ResetPasswordCommand;
import com.dwl.service.system.application.command.user.UpdateUserCommand;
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
 * 系统管理域的应用服务入口，Controller 唯一依赖的对象；认证、管理与查询分别委托
 * {@link UserAuthService}、{@link UserManagementService}、{@link UserQueryService}
 *
 * @Author ByDWL
 */
@Schema(description = """
        用户应用服务
        
        系统管理域的应用服务入口，Controller 唯一依赖的对象；认证、管理与查询分别委托 UserAuthService、UserManagementService、UserQueryService
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class UserApplicationService implements ApplicationService {

    /** 协作依赖：{@link UserAuthService} */
    private final UserAuthService userAuthService;
    /** 协作依赖：{@link UserManagementService} */
    private final UserManagementService userManagementService;
    /** 协作依赖：{@link UserQueryService} */
    private final UserQueryService userQueryService;

    /**
     * 创建用户
     *
     * @param command 创建用户命令
     * @return 新用户 ID
     */
    public Long createUser(CreateUserCommand command) {
        return userManagementService.createUser(command);
    }

    /**
     * 更新用户（资料：真实姓名/邮箱/头像，状态：启用/禁用）
     *
     * @param command 更新用户命令（仅更新非空字段）
     */
    public void updateUser(UpdateUserCommand command) {
        userManagementService.updateUser(command);
    }

    /**
     * 重置密码
     *
     * @param command 重置密码命令
     */
    public void resetPassword(ResetPasswordCommand command) {
        userManagementService.resetPassword(command);
    }

    /**
     * 删除用户（逻辑删除）
     *
     * @param command 删除用户命令
     */
    public void deleteUser(DeleteUserCommand command) {
        userManagementService.deleteUser(command);
    }

    /**
     * 用户登录
     *
     * @param command 用户登录命令
     * @return 登录结果（令牌与用户信息）
     */
    public LoginVO login(LoginUserCommand command) {
        return userAuthService.login(command);
    }

    /**
     * 刷新令牌
     *
     * @param command 刷新令牌命令
     * @return 令牌结果 (令牌 + 类型 + 过期时间)
     */
    public TokenVO refreshToken(RefreshTokenCommand command) {
        return userAuthService.refreshToken(command);
    }

    /**
     * 退出登录
     *
     * @param command 退出登录命令
     */
    public void logout(LogoutCommand command) {
        userAuthService.logout(command);
    }

    /**
     * 分页查询用户
     *
     * @param query 用户分页查询
     * @return 分页用户列表
     */
    public PageResult<UserVO> pageUsers(UserPageQuery query) {
        return userQueryService.pageUsers(query);
    }

    /**
     * 查询用户详情（含角色）
     *
     * @param query 用户详情查询
     * @return 用户详情 VO
     */
    public UserVO getUserDetail(UserDetailQuery query) {
        return userQueryService.getUserDetail(query);
    }
}