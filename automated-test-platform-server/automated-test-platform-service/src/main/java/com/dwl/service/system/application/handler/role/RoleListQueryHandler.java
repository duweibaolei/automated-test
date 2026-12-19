package com.dwl.service.system.application.handler.role;

import com.dwl.dao.system.mapper.role.RoleMapper;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.service.system.application.vo.role.RoleVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色列表查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        角色列表查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleListQueryHandler {

    private final RoleMapper roleMapper;

    /**
     * 处理角色列表查询
     *
     * @return 角色列表
     */
    public List<RoleVO> handle() {
        List<Role> roles = roleMapper.selectList(null);
        return roles.stream().map(RoleVO::from).collect(Collectors.toList());
    }
}
