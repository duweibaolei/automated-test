package com.dwl.service.system.application.handler.user.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.system.mapper.role.RoleMapper;
import com.dwl.dao.system.mapper.user.UserMapper;
import com.dwl.dao.system.mapper.user.UserRoleMapper;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.model.domain.system.entity.UserRole;
import com.dwl.service.system.application.query.user.UserDetailQuery;
import com.dwl.service.system.application.vo.user.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户详情查询处理器
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserDetailQueryHandler {

    /** 协作依赖：{@link UserMapper} */
    private final UserMapper userMapper;
    /** 协作依赖：{@link UserRoleMapper} */
    private final UserRoleMapper userRoleMapper;
    /** 协作依赖：{@link RoleMapper} */
    private final RoleMapper roleMapper;

    /**
     * 处理用户详情查询
     *
     * @param query 用户详情查询
     * @return 用户详情 VO
     */
    public UserVO handle(UserDetailQuery query) {
        // 1. 查用户基本信息
        User user = userMapper.selectById(query.getUserId());
        if (Objects.isNull(user)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        // 2. 查用户角色关联
        LambdaQueryWrapper<UserRole> relationWrapper = new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getUserId, query.getUserId());
        List<UserRole> relations = userRoleMapper.selectList(relationWrapper);

        // 3. 查角色详情（按 roleIds 顺序对齐名称，IN 查询返回顺序不保证；同时过滤已不存在的角色，保持两个列表一一对应）
        List<Long> roleIds = Collections.emptyList();
        List<String> roleNames = Collections.emptyList();
        if (!relations.isEmpty()) {
            List<Long> candidateIds = relations.stream()
                    .map(UserRole::getRoleId)
                    .collect(Collectors.toList());
            List<Role> roles = roleMapper.selectByIds(candidateIds);
            Map<Long, String> roleNameMap = roles.stream()
                    .collect(Collectors.toMap(Role::getId, Role::getRoleName));
            roleIds = candidateIds.stream()
                    .filter(roleNameMap::containsKey)
                    .collect(Collectors.toList());
            roleNames = roleIds.stream()
                    .map(roleNameMap::get)
                    .collect(Collectors.toList());
        }

        // 4. 组装 VO
        UserVO vo = UserVO.from(user);
        vo.setRoleIds(roleIds);
        vo.setRoleNames(roleNames);
        return vo;
    }
}
