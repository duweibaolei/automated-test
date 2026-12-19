package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 用户仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 UserRepositoryImpl，仓储只操作 User 聚合根，
 * 负责用户聚合根的持久化和检索。
 *
 * @Author ByDWL
 */
@Schema(description = """
        用户仓储接口
        
        定义在领域层，实现在基础设施层 UserRepositoryImpl，仓储只操作 User 聚合根，
        负责用户聚合根的持久化和检索。
        """)
public interface UserRepository extends Repository<User, Long> {

    /**
     * 根据用户名查找用户
     *
     * @param username 用户名称
     * @return 用户聚合根，未找到则为空
     */
    Optional<User> findByUsername(String username);

    /**
     * 判断用户名是否存在
     *
     * @param username 用户名称
     * @return 如果存在则为真
     */
    boolean existsByUsername(String username);

    /**
     * 更新最后登录时间
     *
     * @param userId        用户 ID
     * @param lastLoginTime 最后登录时间
     */
    void updateLastLoginTime(Long userId, LocalDateTime lastLoginTime);

    /**
     * 统计角色下关联的用户数量（跨聚合查询，供角色删除前校验）
     *
     * @param roleId 角色 ID
     * @return 关联用户数量
     */
    long countByRoleId(Long roleId);
}
