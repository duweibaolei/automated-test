package com.dwl.service.system.application.handler.role;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.system.mapper.permission.PermissionMapper;
import com.dwl.dao.system.mapper.role.RoleMapper;
import com.dwl.dao.system.mapper.role.RolePermissionMapper;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.model.domain.system.entity.RolePermission;
import com.dwl.service.system.application.query.role.RoleDetailQuery;
import com.dwl.service.system.application.vo.permission.PermissionVO;
import com.dwl.service.system.application.vo.role.RoleVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 角色详情查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        角色详情查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleDetailQueryHandler {

    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final PermissionMapper permissionMapper;

    /**
     * 处理角色详情查询 (含权限列表)
     *
     * @param query 角色详情查询
     * @return 角色详情 VO
     */
    public RoleVO handle(RoleDetailQuery query) {
        // 1. 查角色基本信息
        Role role = roleMapper.selectById(query.getRoleId());
        if (Objects.isNull(role)) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND);
        }

        // 2. 查角色权限关联
        LambdaQueryWrapper<RolePermission> relationWrapper = new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getRoleId, query.getRoleId());
        List<RolePermission> relations = rolePermissionMapper.selectList(relationWrapper);

        // 3. 查权限详情（按 permissionIds 顺序对齐，IN 查询返回顺序不保证；同时过滤已不存在的权限，保持 ID 与 VO 一一对应）
        List<PermissionVO> permissions = Collections.emptyList();
        if (!relations.isEmpty()) {
            List<Long> candidateIds = relations.stream()
                    .map(RolePermission::getPermissionId)
                    .collect(Collectors.toList());
            List<Permission> permList = permissionMapper.selectByIds(candidateIds);
            Map<Long, Permission> permMap = permList.stream()
                    .collect(Collectors.toMap(Permission::getId, p -> p));
            permissions = candidateIds.stream()
                    .filter(permMap::containsKey)
                    .map(permMap::get)
                    .map(PermissionVO::from)
                    .collect(Collectors.toList());
        }

        // 4. 组装 VO
        RoleVO vo = RoleVO.from(role);
        vo.setPermissions(permissions);
        return vo;
    }
}
