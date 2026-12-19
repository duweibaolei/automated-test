package com.dwl.service.system.application.handler.permission;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.EnableStatus;
import com.dwl.dao.system.mapper.permission.PermissionMapper;
import com.dwl.dao.system.mapper.role.RolePermissionMapper;
import com.dwl.dao.system.mapper.user.UserRoleMapper;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.model.domain.system.entity.RolePermission;
import com.dwl.model.domain.system.entity.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;

/**
 * 用户权限查询处理器
 * <p>
 * CQRS 读操作处理器，按 用户 -> 角色 -> 权限 的关联链路查询权限编码
 * 仅返回启用状态的权限，供方法级鉴权装载 GrantedAuthority
 *
 * @Author ByDWL
 */
@Schema(description = """
        用户权限查询处理器
        
        CQRS 读操作处理器，按 用户 -> 角色 -> 权限 的关联链路查询权限编码
        仅返回启用状态的权限，供方法级鉴权装载 GrantedAuthority
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UserPermissionQueryHandler {

    private final UserRoleMapper userRoleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final PermissionMapper permissionMapper;

    /**
     * 查询用户拥有的权限编码
     *
     * @param userId 用户 ID
     * @return 权限编码列表，无权限时返回空列表
     */
    public List<String> handle(Long userId) {
        if (Objects.isNull(userId)) {
            return List.of();
        }

        // 1. 用户 -> 角色
        List<UserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, userId));
        if (CollectionUtils.isEmpty(userRoles)) {
            log.debug("用户未拥有角色：userId={}", userId);
            return List.of();
        }

        List<Long> roleIds = userRoles.stream()
                .map(UserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 2. 角色 -> 权限 ID
        List<RolePermission> rolePermissions = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<RolePermission>().in(RolePermission::getRoleId, roleIds));
        if (CollectionUtils.isEmpty(rolePermissions)) {
            log.debug("角色未拥有权限：userId={}，roleIds={}", userId, roleIds);
            return List.of();
        }

        List<Long> permissionIds = rolePermissions.stream()
                .map(RolePermission::getPermissionId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 3. 权限 ID -> 启用的权限编码
        List<Permission> permissions = permissionMapper.selectList(
                new LambdaQueryWrapper<Permission>()
                        .in(Permission::getId, permissionIds)
                        .eq(Permission::getStatus, EnableStatus.ENABLED.getValue()));

        return permissions.stream()
                .map(Permission::getPermissionCode)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
    }
}
