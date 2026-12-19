package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.system.mapper.permission.PermissionMapper;
import com.dwl.dao.system.mapper.role.RolePermissionMapper;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.model.domain.system.entity.RolePermission;
import com.dwl.model.domain.system.repository.PermissionRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 权限仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 PermissionRepository 接口。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@Schema(description = """
        权限仓储实现
        
        基础设施层，实现领域层定义的 PermissionRepository 接口。
        """)
public class PermissionRepositoryImpl implements PermissionRepository {

    private final PermissionMapper permissionMapper;
    private final RolePermissionMapper rolePermissionMapper;

    /**
     * 根据 ID 查找权限
     *
     * @param id 权限 ID
     * @return 权限对象，未找到返回 null
     */
    @Override
    public Permission findById(Long id) {
        return permissionMapper.selectById(id);
    }

    /**
     * 根据权限编码查找权限
     *
     * @param permissionCode 权限编码
     * @return 权限可选值
     */
    @Override
    public Optional<Permission> findByPermissionCode(String permissionCode) {
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<Permission>()
                .eq(Permission::getPermissionCode, permissionCode);
        return Optional.ofNullable(permissionMapper.selectOne(wrapper));
    }

    /**
     * 判断权限编码是否存在
     *
     * @param permissionCode 权限编码
     * @return 存在返回 true
     */
    @Override
    public boolean existsByPermissionCode(String permissionCode) {
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<Permission>()
                .eq(Permission::getPermissionCode, permissionCode);
        return permissionMapper.exists(wrapper);
    }

    /**
     * 判断指定父权限下是否存在子权限
     *
     * @param parentId 父权限 ID
     * @return 存在子权限返回 true
     */
    @Override
    public boolean existsByParentId(Long parentId) {
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<Permission>()
                .eq(Permission::getParentId, parentId);
        return permissionMapper.exists(wrapper);
    }

    /**
     * 查询所有权限（按排序号升序、创建时间升序）
     *
     * @return 权限对象列表
     */
    @Override
    public List<Permission> findAll() {
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<Permission>()
                .orderByAsc(Permission::getSortOrder)
                .orderByAsc(Permission::getCreatedAt);
        return permissionMapper.selectList(wrapper);
    }

    /**
     * 保存权限（ID 为空则新增，否则更新）
     *
     * @param permission 权限聚合根
     * @return 保存的权限聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Permission save(Permission permission) {
        permissionMapper.insertOrUpdate(permission);
        return permission;
    }

    /**
     * 根据 ID 删除权限（先清理角色关联，再逻辑删除主表）
     *
     * @param id 权限 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        // 先删除角色权限关联，避免脏关联
        LambdaQueryWrapper<RolePermission> wrapper = new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getPermissionId, id);
        rolePermissionMapper.delete(wrapper);
        permissionMapper.deleteById(id);
        log.info("权限删除 ID：{}", id);
    }

    /**
     * 判断权限是否存在
     *
     * @param id 权限 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(permissionMapper.selectById(id));
    }


}
