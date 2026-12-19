package com.dwl.service.system.application.handler.permission;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.system.mapper.permission.PermissionMapper;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.service.system.application.query.permission.PermissionTreeQuery;
import com.dwl.service.system.application.vo.permission.PermissionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 权限树查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装树形 VO, 不经过领域模型
 * 父节点为空或为 0 视为根节点，按排序号、创建时间升序逐层组装
 *
 * @Author ByDWL
 */
@Schema(description = """
        权限树查询处理器
        
        CQRS 读操作处理器，直接查数据库组装树形 VO, 不经过领域模型
        父节点为空或为 0 视为根节点，按排序号、创建时间升序逐层组装
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionTreeQueryHandler {

    private final PermissionMapper permissionMapper;

    /**
     * 处理权限树查询
     *
     * @param query 权限树查询
     * @return 权限树形列表
     */
    public List<PermissionVO> handle(PermissionTreeQuery query) {
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<Permission>()
                .like(StringUtils.isNotNull(query.getPermissionName()),
                        Permission::getPermissionName, query.getPermissionName())
                .eq(Objects.nonNull(query.getStatus()), Permission::getStatus, query.getStatus())
                .orderByAsc(Permission::getSortOrder)
                .orderByAsc(Permission::getCreatedAt);

        List<Permission> permissions = permissionMapper.selectList(wrapper);
        List<PermissionVO> nodes = permissions.stream().map(PermissionVO::from).toList();
        return buildTree(nodes, null);
    }

    /**
     * 递归组装权限树
     *
     * @param nodes    当前层级的候选节点
     * @param parentId 父节点 ID, null 表示根层级
     * @return 当前层级的权限节点列表
     */
    private List<PermissionVO> buildTree(List<PermissionVO> nodes, Long parentId) {
        List<PermissionVO> branch = new ArrayList<>();
        for (PermissionVO node : nodes) {
            Long nodeParentId = node.get(Permission::getParentId);
            boolean matched = Objects.isNull(parentId)
                    ? isRootNode(node)
                    : parentId.equals(nodeParentId);
            if (matched) {
                node.setChildren(buildTree(nodes, node.getId()));
                branch.add(node);
            }
        }
        return branch;
    }

    /**
     * 判断是否为根节点
     *
     * @param node 权限节点
     * @return 根节点返回 true
     */
    private boolean isRootNode(PermissionVO node) {
        Long parentId = node.get(Permission::getParentId);
        return Objects.isNull(parentId) || parentId == 0L;
    }
}
