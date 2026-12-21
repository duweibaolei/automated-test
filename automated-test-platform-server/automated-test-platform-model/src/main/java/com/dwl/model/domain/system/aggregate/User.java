package com.dwl.model.domain.system.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.entity.UserRole;
import com.dwl.model.domain.system.event.*;
import com.dwl.model.domain.system.port.PasswordMatcher;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 用户聚合根
 * <p>
 * 系统管理域的核心聚合根，封装用户的业务规则，
 * 外部只能通过 User 聚合根操作用户及其角色关联，不能直接操作 UserRole 实体。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_user")
@Schema(description = """
        用户聚合根
        
        系统管理域的核心聚合根，封装用户的业务规则，
        外部只能通过 User 聚合根操作用户及其角色关联，不能直接操作 UserRole 实体。
        """)
public class User extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户名称
     */
    @Schema(description = "用户名称",
            example = "admin")
    private String username;

    /**
     * 密码
     */
    @Schema(description = "密码")
    @ToString.Exclude
    private String password;

    /**
     * 真实姓名
     */
    @Schema(description = "真实姓名",
            example = "管理员")
    private String realName;

    /**
     * 邮箱
     */
    @Schema(description = "邮箱",
            example = "dwl@163.com")
    private String email;

    /**
     * 头像 URL
     */
    @Schema(description = "头像 URL")
    private String avatar;

    /**
     * 最后登录时间
     */
    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginTime;

    /**
     * 用户角色关联列表
     */
    @Schema(description = "用户角色关联列表")
    @Builder.Default
    private transient List<UserRole> roles = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建用户
     *
     * @param username 用户名称
     * @param password 加密密码
     * @param realName 真实姓名
     * @param email    邮箱
     * @param roleIds  初始角色 ID 列表
     * @return 新用户聚合根
     */
    public static User create(String username, String password, String realName,
                              String email, List<Long> roleIds) {
        User user = User.builder()
                .username(username)
                .password(password)
                .realName(realName)
                .email(email)
                .status(EnableStatus.ENABLED.getValue())
                .build();

        if (Objects.nonNull(roleIds) && !roleIds.isEmpty()) {
            user.assignRoles(roleIds);
        }

        user.registerEvent(new UserCreatedEvent(user));
        return user;
    }

    /**
     * 分配角色（先清空再分配，保证幂等）
     *
     * @param roleIds 角色 ID 列表
     */
    public void assignRoles(List<Long> roleIds) {
        this.roles.clear();
        if (Objects.nonNull(roleIds)) {
            roleIds.forEach(roleId -> this.roles.add(UserRole.create(this.id, roleId)));
        }
    }

    /**
     * 更新最后登录时间
     */
    public void updateLastLoginTime() {
        this.lastLoginTime = LocalDateTime.now();
    }

    /**
     * 获取不可变的角色列表
     *
     * @return 不可变角色列表
     */
    public List<UserRole> getRoles() {
        return Collections.unmodifiableList(this.roles);
    }

    /**
     * 登录
     * <p>
     * 业务规则：用户必须处于启用状态，密码必须与聚合根内加密密码匹配，登录成功后更新最后登录时间。
     *
     * @param rawPassword     原始密码
     * @param passwordMatcher 密码匹配器
     * @return 用户登录领域事件（不含令牌，令牌由应用层生成并填充）
     * @throws BusinessException 用户已禁用或密码不匹配时抛出
     */
    public UserLoginEvent login(String rawPassword, PasswordMatcher passwordMatcher) {
        if (!isEnabled()) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        if (!passwordMatcher.matches(rawPassword, this.password)) {
            throw new BusinessException(ErrorCode.USER_PASSWORD_ERROR);
        }

        this.updateLastLoginTime();
        UserLoginEvent event = new UserLoginEvent(this);
        this.registerEvent(event);
        return event;
    }

    /**
     * 更新用户资料（真实姓名、邮箱、头像）
     * <p>
     * 业务规则：仅更新非空字段（部分更新语义）、用户名、密码各有独立业务方法，
     * 仅当至少一个字段被更新时才发布资料更新事件。
     *
     * @param realName 真实姓名
     * @param email    邮箱
     * @param avatar   头像 URL
     */
    public void updateProfile(String realName, String email, String avatar) {
        boolean changed = false;
        if (Objects.nonNull(realName)) {
            this.realName = realName;
            changed = true;
        }
        if (Objects.nonNull(email)) {
            this.email = email;
            changed = true;
        }
        if (Objects.nonNull(avatar)) {
            this.avatar = avatar;
            changed = true;
        }
        if (changed) {
            this.registerEvent(new UserProfileUpdatedEvent(this.id, this.username));
        }
    }

    /**
     * 重置密码（管理端设置新密码）
     * <p>
     * 业务规则：直接以已加密密码覆盖，不校验旧密码（管理端强制重置场景）
     * 加密由应用层完成，领域层只持有并更新已加密凭据。
     *
     * @param encodedPassword 已加密的新密码
     */
    public void resetPassword(String encodedPassword) {
        this.password = encodedPassword;
        this.registerEvent(new UserPasswordResetEvent(this.id, this.username));
    }

    /**
     * 启用用户（状态实际发生变化时发布状态变更事件）
     */
    @Override
    public void enable() {
        Integer oldStatus = this.status;
        super.enable();
        this.registerStatusChanged(oldStatus);
    }

    /**
     * 禁用用户（状态实际发生变化时发布状态变更事件）
     */
    @Override
    public void disable() {
        Integer oldStatus = this.status;
        super.disable();
        this.registerStatusChanged(oldStatus);
    }

    /**
     * 切换启停状态（状态实际发生变化时发布状态变更事件）
     *
     * @param status 目标状态，为空则不处理
     */
    @Override
    public void changeStatus(Integer status) {
        Integer oldStatus = this.status;
        super.changeStatus(status);
        this.registerStatusChanged(oldStatus);
    }

    /**
     * 状态发生变化时发布用户状态变更事件
     *
     * @param oldStatus 变更前状态
     */
    private void registerStatusChanged(Integer oldStatus) {
        if (!Objects.equals(oldStatus, this.status)) {
            this.registerEvent(new UserStatusChangedEvent(this.id, this.username,
                    oldStatus, this.status));
        }
    }
}
