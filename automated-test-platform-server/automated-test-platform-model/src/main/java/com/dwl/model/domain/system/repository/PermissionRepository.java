package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.Permission;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Optional;

/**
 * 权限仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 PermissionRepositoryImpl，仓储只操作 Permission 聚合根，负责聚合根的持久化和检索。
 *
 * @Author ByDWL
 */
@Schema(description = """
        权限仓储接口
        
        定义在领域层，实现在基础设施层 PermissionRepositoryImpl，仓储只操作 Permission 聚合根，负责聚合根的持久化和检索。
        """)
public interface PermissionRepository extends Repository<Permission, Long> {


    /**
     * 根据权限编码查找权限
     *
     * @param permissionCode 权限编码
     * @return 权限聚合根，未找到则为空
     */
    Optional<Permission> findByPermissionCode(String permissionCode);

    /**
     * 判断权限编码是否存在
     *
     * @param permissionCode 权限编码
     * @return 存在返回 true
     */
    boolean existsByPermissionCode(String permissionCode);

    /**
     * 判断指定父权限下是否存在子权限
     *
     * @param parentId 父权限 ID
     * @return 存在子权限返回 true
     */
    boolean existsByParentId(Long parentId);

}
