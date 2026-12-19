package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.system.mapper.role.RoleMapper;
import com.dwl.dao.system.mapper.role.RolePermissionMapper;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.model.domain.system.entity.RolePermission;
import com.dwl.model.domain.system.repository.RoleRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 角色仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 RoleRepository 接口。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
@Schema(description = """
        角色仓储实现
        
        基础设施层，实现领域层定义的 RoleRepository 接口。
        """)
public class RoleRepositoryImpl implements RoleRepository {


    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;

    /**
     * 根据 ID 查找角色
     *
     * @param id 角色 ID
     * @return 角色对象，未找到返回 null
     */
    @Override
    public Role findById(Long id) {
        Role role = roleMapper.selectById(id);
        if (Objects.nonNull(role)) {
            loadPermissions(role);
        }
        return role;
    }

    /**
     * 根据角色编码查找角色
     *
     * @param roleCode 角色编码
     * @return 角色可选值
     */
    @Override
    public Optional<Role> findByRoleCode(String roleCode) {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<Role>()
                .eq(Role::getRoleCode, roleCode);
        return Optional.ofNullable(roleMapper.selectOne(wrapper)).map(role -> {
            loadPermissions(role);
            return role;
        });
    }

    /**
     * 判断角色编码是否存在
     *
     * @param roleCode 角色编码
     * @return 存在返回 true
     */
    @Override
    public boolean existsByRoleCode(String roleCode) {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<Role>()
                .eq(Role::getRoleCode, roleCode);
        return roleMapper.exists(wrapper);
    }

    /**
     * 查询所有角色
     *
     * @return 角色对象列表
     */
    @Override
    public List<Role> findAll() {
        return roleMapper.selectList(null);
    }

    /**
     * 保存角色及其权限关联（聚合根整体持久化）
     *
     * @param role 角色聚合根
     * @return 保存的角色聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Role save(Role role) {
        roleMapper.insertOrUpdate(role);

        // 关联表先物理删除旧关联再插入；若走逻辑删除会堆积 is_delete=1 旧行
        rolePermissionMapper.deleteByRoleIdPhysically(role.getId());

        if (!CollectionUtils.isEmpty(role.getPermissions())) {
            role.getPermissions().forEach(rp -> {
                rp.setRoleId(role.getId());
                rolePermissionMapper.insert(rp);
            });
        }

        return role;
    }

    /**
     * 根据 ID 删除角色（逻辑删除）
     *
     * @param id 角色 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        roleMapper.deleteById(id);
        rolePermissionMapper.deleteByRoleIdPhysically(id);
    }

    /**
     * 判断角色是否存在
     *
     * @param id 角色 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(roleMapper.selectById(id));
    }

    /* ================================================================
     * 私有方法
     * ================================================================ */

    /**
     * 加载聚合内的权限关联
     *
     * @param role 角色对象
     */
    private void loadPermissions(Role role) {
        LambdaQueryWrapper<RolePermission> wrapper = new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getRoleId, role.getId());
        List<RolePermission> permissions = rolePermissionMapper.selectList(wrapper);
        role.setPermissions(new ArrayList<>(permissions));
    }

}
