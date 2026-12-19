package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.dao.system.mapper.user.UserMapper;
import com.dwl.dao.system.mapper.user.UserRoleMapper;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.entity.UserRole;
import com.dwl.model.domain.system.repository.UserRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 用户仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 UserRepository 接口。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
@Schema(description = """
        用户仓储实现
        
        基础设施层，实现领域层定义的 UserRepository 接口。
        """)
public class UserRepositoryImpl implements UserRepository {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;

    /**
     * 根据 ID 查找用户
     *
     * @param id 用户 ID
     * @return 用户对象，未找到返回 null
     */
    @Override
    public User findById(Long id) {
        User user = userMapper.selectById(id);
        if (Objects.nonNull(user)) {
            loadRoles(user);
        }
        return user;
    }

    /**
     * 根据用户名查找用户
     *
     * @param username 用户名称
     * @return 用户可选值
     */
    @Override
    public Optional<User> findByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username);
        return Optional.ofNullable(userMapper.selectOne(wrapper)).map(user -> {
            loadRoles(user);
            return user;
        });
    }

    /**
     * 判断用户名是否存在
     *
     * @param username 用户名称
     * @return 存在返回 true
     */
    @Override
    public boolean existsByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username);
        return userMapper.exists(wrapper);
    }

    /**
     * 更新最后登录时间
     *
     * @param userId        用户 ID
     * @param lastLoginTime 最后登录时间
     */
    @Override
    public void updateLastLoginTime(Long userId, LocalDateTime lastLoginTime) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getLastLoginTime, lastLoginTime);
        userMapper.update(wrapper);
    }

    /**
     * 统计角色下关联的用户数量
     *
     * @param roleId 角色 ID
     * @return 关联用户数量
     */
    @Override
    public long countByRoleId(Long roleId) {
        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getRoleId, roleId);
        return userRoleMapper.selectCount(wrapper);
    }

    /**
     * 保存用户
     *
     * @param user 用户对象
     * @return 用户对象
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public User save(User user) {
        userMapper.insertOrUpdate(user);

        // 关联表先物理删除旧关联再插入；若走逻辑删除会堆积 is_delete=1 旧行
        userRoleMapper.deleteByUserIdPhysically(user.getId());

        if (!CollectionUtils.isEmpty(user.getRoles())) {
            user.getRoles().forEach(ur -> {
                ur.setUserId(user.getId());
                userRoleMapper.insert(ur);
            });
        }

        return user;
    }

    /**
     * 根据 ID 删除用户
     *
     * @param id 用户 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        userMapper.deleteById(id);
        userRoleMapper.deleteByUserIdPhysically(id);
    }

    /**
     * 检查用户是否存在
     *
     * @param id 用户 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(userMapper.selectById(id));
    }

    /* ================================================================
     * 私有方法
     * ================================================================ */

    /**
     * 加载聚合内的角色关联
     *
     * @param user 用户对象
     */
    private void loadRoles(User user) {
        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getUserId, user.getId());
        List<UserRole> roles = userRoleMapper.selectList(wrapper);
        user.setRoles(new ArrayList<>(roles));
    }

}
