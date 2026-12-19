package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Optional;

/**
 * 角色仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 RoleRepositoryImpl，仓储只操作 Role 聚合根，
 * 负责角色聚合根（含权限关联）的持久化和检索。
 *
 * @Author ByDWL
 */
@Schema(description = """
        角色仓储接口
        
        定义在领域层，实现在基础设施层 RoleRepositoryImpl，仓储只操作 Role 聚合根，
        负责角色聚合根（含权限关联）的持久化和检索。
        """)
public interface RoleRepository extends Repository<Role, Long> {

    /**
     * 根据角色编码查找角色
     *
     * @param roleCode 角色编码
     * @return 角色聚合根，未找到则为空
     */
    Optional<Role> findByRoleCode(String roleCode);

    /**
     * 判断角色编码是否存在
     *
     * @param roleCode 角色编码
     * @return 存在返回 true
     */
    boolean existsByRoleCode(String roleCode);
}
